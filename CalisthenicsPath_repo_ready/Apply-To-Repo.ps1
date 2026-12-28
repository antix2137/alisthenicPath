
$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Split-Path -Parent $scriptDir

if (!(Test-Path (Join-Path $repoRoot ".git"))) {
    throw "Repository root not found."
}

$remote = git -C $repoRoot remote get-url origin
if ($remote -notmatch "antix2137/alisthenicPath") {
    throw "Wrong GitHub repository."
}

$branch = git -C $repoRoot branch --show-current
if ($branch -ne "main") {
    throw "Current branch is not main."
}

Write-Host "Copying project files..."

Get-ChildItem -LiteralPath $scriptDir -Force |
    Where-Object { $_.Name -ne "Apply-To-Repo.ps1" } |
    ForEach-Object {
        Copy-Item -LiteralPath $_.FullName -Destination $repoRoot -Recurse -Force
    }

git -C $repoRoot add .

if ($LASTEXITCODE -ne 0) {
    throw "git add failed."
}

git -C $repoRoot diff --cached --quiet
if ($LASTEXITCODE -eq 0) {
    Write-Host "No changes to commit."
    exit 0
}

git -C $repoRoot commit -m "Import integrated Android 0.2 source"
if ($LASTEXITCODE -ne 0) {
    throw "Commit failed."
}

git -C $repoRoot push origin main
if ($LASTEXITCODE -ne 0) {
    throw "Push failed. Check GitHub authentication."
}

Write-Host "Project successfully pushed to GitHub."

