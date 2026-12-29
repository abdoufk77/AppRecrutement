param(
    [ValidatePattern('^[a-z0-9]+$')][string]$Region = 'norwayeast',
    [Parameter(Mandatory)][guid]$Subscription,
    [Parameter(Mandatory)][string]$AcrName,
    [Parameter(Mandatory)][ipaddress]$SshIp,
    [Parameter(Mandatory)][string]$PublicKey,
    [Parameter(Mandatory)][ValidatePattern('^[a-f0-9]{40}$')][string]$ImageTag
)
$ErrorActionPreference = 'Stop'
function Invoke-Checked($Program) {
    $result = & $Program @args
    if ($LASTEXITCODE -ne 0) { throw "Echec de $Program $($args[0])" }
    return $result
}
function Azure {
    Invoke-Checked az @args --only-show-errors -o json | Out-String | ConvertFrom-Json
}
function Grant-Role($Principal, $Role, $Scope) {
    $existing = Azure role assignment list --scope $Scope --query "[?principalId=='$Principal' && roleDefinitionName=='$Role'].id"
    if (!$existing) {
        Azure role assignment create --assignee-object-id $Principal --assignee-principal-type ServicePrincipal --role $Role --scope $Scope | Out-Null
    }
}

$repo = Invoke-Checked gh repo view --json nameWithOwner --jq .nameWithOwner
$origin = Invoke-Checked git remote get-url origin
if ($origin -notin @("git@github.com:$repo.git", "https://github.com/$repo.git", "https://github.com/$repo")) {
    throw "Depot inattendu : $repo"
}
$ssh = (Get-Content -Raw -LiteralPath $PublicKey).Trim()
if ($ssh -notmatch '^ssh-rsa [a-zA-Z0-9+/=]+( .*)?$') { throw 'Cle publique RSA attendue' }
if ($SshIp.AddressFamily -ne 'InterNetwork') { throw 'IPv4 requise' }
$account = Azure account show --subscription $Subscription
if ($account.id -ne $Subscription) { throw 'Abonnement incorrect' }
Invoke-Checked az account set --subscription $Subscription
$dev = Azure vm show -g rg-recruitai-dev -n vm-recruitai-dev
$size = $dev.hardwareProfile.vmSize
$acr = Azure acr show -n $AcrName
if ($acr.publicNetworkAccess -eq 'Disabled') { throw 'ACR inaccessible depuis le reseau TEST' }
try {
    $previousTag = $env:IMAGE_TAG
    $previousRegistry = $env:ACR_LOGIN_SERVER
    $env:IMAGE_TAG = $ImageTag
    $env:ACR_LOGIN_SERVER = $acr.loginServer
    $images = Invoke-Checked docker compose -f docker-compose.yml -f docker-compose.dev.yml -f docker-compose.test.yml config --images
} finally {
    $env:IMAGE_TAG = $previousTag
    $env:ACR_LOGIN_SERVER = $previousRegistry
}
$release = @($images | Where-Object { $_.StartsWith("$($acr.loginServer)/recruitai/") } | Sort-Object -Unique)
if ($release.Count -ne 11) { throw '11 images applicatives attendues' }
$sku = Azure vm list-skus -l $region --size $size --resource-type virtualMachines --all --query "[?name=='$size'] | [0]"
if (!$sku -or ($sku.restrictions.type -contains 'Location')) { throw "Taille indisponible : $size" }
$usage = Azure vm list-usage -l $region
$cores = [int]($sku.capabilities | Where-Object name -eq vCPUs).value
foreach ($quota in @('cores', $sku.family)) {
    $entry = $usage | Where-Object { $_.name.value -eq $quota }
    if (!$entry -or !$cores -or ($entry.limit - $entry.currentValue) -lt $cores) {
        throw "Verifier le quota $quota dans $region pour $size"
    }
}
$group = 'rg-recruitai-test'
$state = 'rg-recruitai-test-state'
$store = 'recruittest' + $account.id.Replace('-','').Substring(0,12)
foreach ($name in @($group, $state)) {
    if ((Azure group exists -n $name) -and (Azure group show -n $name).tags.owner -ne 'recruitai-test') {
        throw "Groupe existant non dedie : $name"
    }
    if ((Azure group exists -n $name) -and (Azure group show -n $name).tags.deploymentRegion -notin @($null, $Region)) {
        throw "Region incompatible pour $name"
    }
}
$token = 'recruitai-test-pull'
$map = 'recruitai-test-read'
$permissions = @()
$repositories = @()
foreach ($image in $release) {
    $repository = $image.Substring($acr.loginServer.Length + 1).Split(':')[0]
    $repositories += @('--repository', $repository, 'content/read', 'metadata/read')
    $permissions += @("repositories/$repository/content/read", "repositories/$repository/metadata/read")
}
$scopeMap = Azure acr scope-map list -r $AcrName --query "[?name=='$map'] | [0]"
if (!$scopeMap) {
    $scopeMap = Azure acr scope-map create -n $map -r $AcrName @repositories
}
if (!$scopeMap.actions -or (Compare-Object $permissions $scopeMap.actions)) { throw 'Permissions ACR TEST inattendues' }
$reader = Azure acr token list -r $AcrName --query "[?name=='$token'] | [0]"
if (!$reader) {
    Azure acr token create -n $token -r $AcrName --scope-map $map --no-passwords | Out-Null
} elseif ($reader.scopeMapId -ne $scopeMap.id -or $reader.status -ne 'enabled') {
    throw 'Jeton TEST incompatible'
}
$password = Azure acr token credential generate -n $token -r $AcrName --password1 --days 7 --query 'passwords[0]'
$auth = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("${token}:$($password.value)"))
if (!$password.value) { throw 'Identifiant de lecture TEST indisponible' }
$server = $acr.loginServer
$headers = @{Accept='application/vnd.oci.image.index.v1+json, application/vnd.docker.distribution.manifest.list.v2+json, application/vnd.docker.distribution.manifest.v2+json, application/vnd.oci.image.manifest.v1+json'}
foreach ($image in $release) {
    $path = $image.Substring($acr.loginServer.Length + 1).Replace(':','/manifests/')
    $repoName = $path.Split('/')[0..1] -join '/'
    $url = "https://$server/oauth2/token?service=$server&scope=repository:${repoName}:pull"
    $access = Invoke-RestMethod -Uri $url -Headers @{Authorization="Basic $auth"}
    $bearer = if ($access.token) { $access.token } else { $access.access_token }
    if (!$bearer) { throw "Acces refuse : $repoName" }
    $headers.Authorization = "Bearer $bearer"
    Invoke-WebRequest -UseBasicParsing -Method Head -Uri "https://$($acr.loginServer)/v2/$path" -Headers $headers | Out-Null
}
foreach ($name in @($group, $state)) {
    if (!(Azure group exists -n $name)) { Azure group create -n $name -l $region --tags owner=recruitai-test | Out-Null }
    Azure group update -n $name --set tags.deploymentRegion=$region | Out-Null
}
foreach ($ns in @('Microsoft.Compute','Microsoft.Network','Microsoft.Storage','Microsoft.ManagedIdentity')) {
    if ((Azure provider show -n $ns).registrationState -ne 'Registered') {
        Invoke-Checked az provider register -n $ns --wait
    }
}
$storage = Azure storage account list -g $state --query "[?name=='$store'] | [0]"
if (!$storage) {
    $storage = Azure storage account create -n $store -g $state -l $region --sku Standard_LRS --kind StorageV2 --allow-blob-public-access false --min-tls-version TLS1_2
}
$ci = Azure identity create -g $state -l $Region -n github-recruitai-test
$vm = Azure identity create -g $state -l $Region -n pull-recruitai-test
$repository = Invoke-Checked gh api "repos/$repo" | ConvertFrom-Json
$subject = "repo:$($repository.owner.login)@$($repository.owner.id)/$($repository.name)@$($repository.id):environment:test"
$cred = Azure identity federated-credential list -g $state --identity-name $ci.name --query "[?name=='github-test'] | [0]"
if (!$cred) {
    Azure identity federated-credential create -g $state --identity-name $ci.name -n github-test --issuer https://token.actions.githubusercontent.com --subject $subject --audiences api://AzureADTokenExchange | Out-Null
} elseif ($cred.subject -ceq "repo:${repo}:environment:test") {
    Azure identity federated-credential update -g $state --identity-name $ci.name -n github-test --subject $subject | Out-Null
} elseif ($cred.subject -cne $subject) { throw 'Sujet OIDC incorrect' }

Grant-Role $ci.principalId 'Contributor' (Azure group show -n $group).id
Grant-Role $ci.principalId 'Managed Identity Operator' $vm.id
foreach ($container in @('tfstate','releases')) {
    Invoke-Checked az storage container-rm create -g $state --storage-account $store -n $container -o none
    $scope = "$($storage.id)/blobServices/default/containers/$container"
    Grant-Role $ci.principalId 'Storage Blob Data Contributor' $scope
    if ($container -eq 'releases') { Grant-Role $vm.principalId 'Storage Blob Data Reader' $scope }
}

$endpoint = "repos/$repo/environments/test"
'{"deployment_branch_policy":{"protected_branches":false,"custom_branch_policies":true}}' | gh api -X PUT $endpoint --input - --silent
if ($LASTEXITCODE) { throw 'Configuration environnement GitHub impossible' }
$rules = (Invoke-Checked gh api "$endpoint/deployment-branch-policies" | ConvertFrom-Json).branch_policies
foreach ($pattern in @('test-deploy-*','test-destroy-*')) {
    if (!($rules | Where-Object { $_.name -eq $pattern -and $_.type -eq 'tag' })) {
        Invoke-Checked gh api -X POST "$endpoint/deployment-branch-policies" -f "name=$pattern" -f type=tag --silent
    }
}
$password.value | gh secret set TEST_PULL_PASSWORD --env test
if ($LASTEXITCODE) { throw 'Enregistrement du secret TEST impossible' }
$settings = @{
    TEST_CLIENT_ID=$ci.clientId
    TEST_TENANT_ID=$account.tenantId
    TEST_SUBSCRIPTION_ID=$account.id
    TEST_STORAGE=$store
    TEST_IDENTITY_ID=$vm.id.Replace('/resourcegroups/', '/resourceGroups/')
    TEST_VM_CLIENT_ID=$vm.clientId
    TEST_VM_SIZE=$size
    TEST_SSH_IP=$SshIp.ToString()
    TEST_SSH_KEY=$ssh
    TEST_REGISTRY=$acr.loginServer
    TEST_IMAGE_TAG=$ImageTag
}
foreach ($item in $settings.GetEnumerator()) {
    Invoke-Checked gh variable set $item.Key --env test --body $item.Value
}
Write-Host "TEST configure : $size / $region / $store"
