terraform {
  required_version = "~> 1.11.0"
  backend "azurerm" {
    container_name   = "tfstate"
    key              = "test/terraform.tfstate"
    use_oidc         = true
    use_azuread_auth = true
  }
  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 4.0"
    }
  }
}

provider "azurerm" {
  features {}
  resource_provider_registrations = "none"
}

variable "ssh_public_key" {
  type = string
}
variable "ssh_ip" {
  type = string
  validation {
    condition     = can(cidrnetmask("${var.ssh_ip}/32"))
    error_message = "Adresse IPv4 unique requise."
  }
}
variable "identity_id" {
  type = string
}
variable "vm_size" {
  type = string
}
data "azurerm_resource_group" "test" {
  name = "rg-recruitai-test"
}

locals {
  group  = data.azurerm_resource_group.test.name
  region = data.azurerm_resource_group.test.tags["deploymentRegion"]
}

resource "azurerm_virtual_network" "test" {
  name                = "vnet-recruitai-test"
  location            = local.region
  resource_group_name = local.group
  address_space       = ["10.82.0.0/16"]
}

resource "azurerm_subnet" "test" {
  name                 = "test"
  resource_group_name  = local.group
  virtual_network_name = azurerm_virtual_network.test.name
  address_prefixes     = ["10.82.1.0/24"]
}

resource "azurerm_network_security_group" "test" {
  name                = "nsg-recruitai-test"
  location            = local.region
  resource_group_name = local.group
  security_rule {
    name                       = "SSH-admin"
    priority                   = 100
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_port_range          = "*"
    destination_port_range     = "22"
    source_address_prefix      = "${var.ssh_ip}/32"
    destination_address_prefix = "*"
  }
}

resource "azurerm_public_ip" "test" {
  name                = "pip-recruitai-test"
  location            = local.region
  resource_group_name = local.group
  allocation_method   = "Static"
  sku                 = "Standard"
}

resource "azurerm_network_interface" "test" {
  name                = "nic-recruitai-test"
  location            = local.region
  resource_group_name = local.group
  ip_configuration {
    name                          = "test"
    subnet_id                     = azurerm_subnet.test.id
    private_ip_address_allocation = "Dynamic"
    public_ip_address_id          = azurerm_public_ip.test.id
  }
}

resource "azurerm_network_interface_security_group_association" "test" {
  network_interface_id      = azurerm_network_interface.test.id
  network_security_group_id = azurerm_network_security_group.test.id
}

resource "azurerm_linux_virtual_machine" "test" {
  name                            = "vm-recruitai-test"
  location                        = local.region
  resource_group_name             = local.group
  size                            = var.vm_size
  admin_username                  = "azureuser"
  disable_password_authentication = true
  network_interface_ids           = [azurerm_network_interface.test.id]
  depends_on                      = [azurerm_network_interface_security_group_association.test]
  custom_data                     = filebase64("${path.module}/cloud-init.yaml")
  admin_ssh_key {
    username   = "azureuser"
    public_key = var.ssh_public_key
  }
  identity {
    type         = "UserAssigned"
    identity_ids = [var.identity_id]
  }
  os_disk {
    caching              = "ReadWrite"
    storage_account_type = "StandardSSD_LRS"
    disk_size_gb         = 64
  }
  source_image_reference {
    publisher = "Canonical"
    offer     = "ubuntu-24_04-lts"
    sku       = "server"
    version   = "latest"
  }
}
output "vm_name" {
  value = azurerm_linux_virtual_machine.test.name
}
output "public_ip" {
  value = azurerm_public_ip.test.ip_address
}
