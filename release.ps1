# Publishes a new version: sets mod_version, builds and tests, commits, tags, pushes,
# and creates a GitHub release with the jar. Everyone running an older version then
# sees the update banner the next time they open the Crafting Status screen.
#
#   ./release.ps1 0.2.1 "Short description of what's new"
#
# Needs: git, the GitHub CLI (gh) logged in with write access to the repo, and a clean
# main branch that is up to date with origin.
param(
    [Parameter(Mandatory = $true)][string]$Version,
    [Parameter(Mandatory = $true)][string]$Notes
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

function Invoke-Checked([string]$what, [scriptblock]$cmd) {
    # git and gradle print progress on stderr. Windows PowerShell 5.1 turns that into an error when
    # output is redirected, so judge success by the exit code only.
    $ErrorActionPreference = 'Continue'
    & $cmd
    if ($LASTEXITCODE -ne 0) { throw "$what failed (exit $LASTEXITCODE)" }
}

if ($Version -notmatch '^\d+\.\d+\.\d+$') { throw "Version must look like 1.2.3, got '$Version'" }
$tag = "v$Version"

# Preconditions: on main, clean, up to date, version is new.
$branch = (git rev-parse --abbrev-ref HEAD).Trim()
if ($branch -ne 'main') { throw "Release from main (you are on '$branch')" }
if (git status --porcelain) { throw 'Working tree has uncommitted changes; commit or stash them first' }
Invoke-Checked 'git fetch' { git fetch --tags origin }
if ((git rev-parse HEAD).Trim() -ne (git rev-parse origin/main).Trim()) {
    throw 'main differs from origin/main; pull or push first'
}
if (git tag --list $tag) { throw "Tag $tag already exists" }
$current = (Select-String -Path gradle.properties -Pattern '^mod_version=(.+)$').Matches[0].Groups[1].Value.Trim()
$cur = [version]$current; $new = [version]$Version
if ($new -le $cur) { throw "New version $Version must be higher than the current $current" }

# Set the version and build (runs the unit tests).
$props = Get-Content gradle.properties
$props = $props -replace '^mod_version=.*$', "mod_version=$Version"
[System.IO.File]::WriteAllLines((Join-Path $PSScriptRoot 'gradle.properties'), $props)
$gradle = if ($env:OS -eq 'Windows_NT') { '.\gradlew.bat' } else { './gradlew' }
Invoke-Checked 'build' { & $gradle build --console=plain }
$jar = "build/libs/ae2statusui-1.20.1-forge-$Version.jar"
if (-not (Test-Path $jar)) { throw "Build did not produce $jar" }

# Commit, tag, push, release.
Invoke-Checked 'git commit' { git commit -am "Release $tag" }
Invoke-Checked 'git tag' { git tag -a $tag -m "Release $tag" }
Invoke-Checked 'git push' { git push origin main $tag }
Invoke-Checked 'gh release' { gh release create $tag $jar --title $tag --notes $Notes }
Write-Host "Released $tag with $jar"
