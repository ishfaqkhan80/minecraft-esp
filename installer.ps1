# Installs Spillersporing in the Minecraft launcher on Windows: Fabric, Fabric API and the mod.
# Usage: installer.cmd, or with another Minecraft folder: installer.cmd -Mappe "D:\Games\.minecraft"
param([string]$Mappe = "$env:APPDATA\.minecraft")

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$mc = '26.4.1'
$loader = '0.20.1'
$versjon = "fabric-loader-$loader-$mc"
$api = 'fabric-api-0.170.1+26.4.1.jar'
$apiUrl = 'https://cdn.modrinth.com/data/P7dR8mSH/versions/PBs6hru1/fabric-api-0.170.1%2B26.4.1.jar'
$apiSha512 = '376b56e67cd1fba6d07580b5fe905e7a8ae9b624aa19ea5014cee05e077c72153f50a03b6c23dc8f3f28069c86418260149201a787eb21a7aed4c07852d0f5f4'

function Stopp($melding) { Write-Host "ERROR: $melding" -ForegroundColor Red; exit 1 }

try {
	$jar = @(Get-ChildItem "$PSScriptRoot\ferdig\spillersporing-*.jar")
	if ($jar.Count -ne 1) { Stopp "Could not find the mod file in $PSScriptRoot\ferdig. Download the whole repo, and unzip it first." }

	# The launcher from the Microsoft Store has its own profile file.
	$profiler = @('launcher_profiles.json', 'launcher_profiles_microsoft_store.json' |
		ForEach-Object { Join-Path $Mappe $_ } | Where-Object { Test-Path -LiteralPath $_ })
	if (-not $profiler) { Stopp "Could not find Minecraft Java Edition in $Mappe. Open the Minecraft launcher once, close it, and try again." }
	if (Get-Process MinecraftLauncher, Minecraft -ErrorAction SilentlyContinue) { Stopp 'Close the Minecraft launcher, and try again.' }

	$tmp = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid())
	[void](New-Item -ItemType Directory $tmp)
	try {
		Write-Host "Downloading Fabric $loader ..."
		Invoke-WebRequest -UseBasicParsing "https://meta.fabricmc.net/v2/versions/loader/$mc/$loader/profile/json" -OutFile "$tmp\versjon.json"
		if ((Get-Content -Raw "$tmp\versjon.json" | ConvertFrom-Json).id -ne $versjon) { Stopp 'Unexpected answer from Fabric.' }
		Write-Host 'Downloading Fabric API ...'
		Invoke-WebRequest -UseBasicParsing $apiUrl -OutFile "$tmp\api.jar"
		if ((Get-FileHash -Algorithm SHA512 "$tmp\api.jar").Hash -ne $apiSha512) { Stopp 'Fabric API has the wrong checksum. Nothing is installed.' }

		$versjonsmappe = Join-Path $Mappe "versions\$versjon"
		$mods = Join-Path $Mappe 'mods'
		[void](New-Item -ItemType Directory -Force $versjonsmappe, $mods)
		Copy-Item "$tmp\versjon.json" (Join-Path $versjonsmappe "$versjon.json") -Force
		Get-ChildItem -LiteralPath $mods -Filter 'spillersporing-*.jar' | Remove-Item
		Copy-Item "$tmp\api.jar" (Join-Path $mods $api) -Force
		Copy-Item $jar[0].FullName $mods
	} finally {
		Remove-Item -Recurse -Force $tmp
	}

	$utenBom = New-Object Text.UTF8Encoding $false
	foreach ($fil in $profiler) {
		$tekst = [IO.File]::ReadAllText($fil)
		if ($tekst -match '"spillersporing"\s*:') { continue }
		$start = [regex]::Match($tekst, '"profiles"\s*:\s*\{')
		if (-not $start.Success) { Write-Warning "Could not add a profile to $fil. Choose the version $versjon yourself in the launcher."; continue }
		$etter = $start.Index + $start.Length
		$nå = [DateTime]::UtcNow.ToString("yyyy-MM-dd'T'HH:mm:ss.fff'Z'")
		$ny = "`n    `"spillersporing`" : { `"created`" : `"$nå`", `"icon`" : `"Grass`", `"lastUsed`" : `"$nå`", `"lastVersionId`" : `"$versjon`", `"name`" : `"Spillersporing`", `"type`" : `"custom`" }"
		if ($tekst.Substring($etter).TrimStart()[0] -ne '}') { $ny += ',' }
		$resultat = $tekst.Insert($etter, $ny)
		[void]($resultat | ConvertFrom-Json)
		Copy-Item -LiteralPath $fil "$fil.spillersporing-kopi" -Force
		[IO.File]::WriteAllText($fil, $resultat, $utenBom)
	}

	$andre = @(Get-ChildItem -LiteralPath $mods -Filter '*.jar' | Where-Object { $_.Name -ne $api -and $_.Name -notlike 'spillersporing-*' })
	if ($andre) { Write-Host "Note: You also have other mods. They must support Minecraft $mc, or the game will not start:`n  $($andre.Name -join "`n  ")" -ForegroundColor Yellow }
	Write-Host "`nDONE. Open the Minecraft launcher, choose `"Spillersporing`" and press Play." -ForegroundColor Green
} catch {
	Stopp $_.Exception.Message
}
