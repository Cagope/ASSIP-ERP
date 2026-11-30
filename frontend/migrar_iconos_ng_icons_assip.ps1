# ASSIP ERP - Migracion localizada de Lucide Angular a Ng Icons 34
# Ejecutar desde la carpeta frontend. No modifica SCSS ni navegacion.
$ErrorActionPreference = 'Stop'
$paths = @(
  'src\app\layout\main-menu.component.ts',
  'src\app\layout\main-menu.component.html',
  'src\app\features\inicio\inicio.component.ts',
  'src\app\features\inicio\inicio.component.html'
)
foreach ($path in $paths) {
  if (-not (Test-Path -LiteralPath $path)) { throw "No existe: $path" }
}
$tsPaths = @($paths[0], $paths[2])
$iconNames = @('UserRound','Landmark','Calculator','Building2','Users','ShieldCheck','FileText','Settings','LockKeyhole','PiggyBank','Wallet','HandCoins','Search')
$encoding = New-Object System.Text.UTF8Encoding($false)
$original = @{}
$changed = @{}
foreach ($path in $paths) { $original[$path] = [System.IO.File]::ReadAllText((Resolve-Path $path).Path, [System.Text.Encoding]::UTF8) }
foreach ($path in $tsPaths) {
  $content = $original[$path]
  $pattern = '(?s)import\s*\{(?<imports>[^}]+)\}\s*from\s*[\x27\x22]lucide-angular[\x27\x22];'
  $match = [regex]::Match($content, $pattern)
  if (-not $match.Success) { throw "No se encontro import lucide-angular: $path" }
  foreach ($name in $iconNames) {
    if ($match.Groups['imports'].Value -notmatch "\b$name\b") { throw "Falta el icono $name en $path" }
  }
  $import = "import { NgIcon } from '@ng-icons/core';`r`nimport {`r`n" + (($iconNames | ForEach-Object { "  lucide$_" }) -join ",`r`n") + "`r`n} from '@ng-icons/lucide';"
  $content = $content.Substring(0,$match.Index) + $import + $content.Substring($match.Index+$match.Length)
  $content = $content.Replace('LucideAngularModule', 'NgIcon')
  # Reemplazar solo referencias de iconos en el objeto icons; nunca otras variables del componente.
  $mapMatch = [regex]::Match($content, '(?s)(?<start>\bicons\s*:\s*Record<string,\s*any>\s*=\s*\{)(?<body>.*?)(?<end>\};)')
  if (-not $mapMatch.Success) { throw "No se encontro mapa icons: $path" }
  $body = $mapMatch.Groups['body'].Value
  foreach ($name in $iconNames) { $body = [regex]::Replace($body, "(:\s*)\b$name\b", ('${1}lucide' + $name)) }
  $content = $content.Substring(0,$mapMatch.Groups['body'].Index) + $body + $content.Substring($mapMatch.Groups['body'].Index+$mapMatch.Groups['body'].Length)
  $changed[$path] = $content
}
foreach ($path in @($paths[1],$paths[3])) {
  $content = $original[$path]
  if ($content -notmatch '<lucide-icon\b') { throw "No se encontro lucide-icon: $path" }
  $content = $content.Replace('<lucide-icon','<ng-icon').Replace('</lucide-icon>','</ng-icon>')
  $content = $content.Replace('[img]="','[svg]="')
  if ($path -eq $paths[1]) {
    # El menu tenia 18px definidos en SCSS: establecer explicitamente el SVG a 18px.
    $content = [regex]::Replace($content, '(?s)(<ng-icon\b[^>]*?class="menu-icon")', '$1' + "`r`n            [size]=`"18`"")
  }
  $changed[$path] = $content
}
# Verificar que todos los reemplazos se hayan realizado antes de escribir.
foreach ($path in $paths) {
  if ($changed[$path] -match 'lucide-angular|LucideAngularModule|<lucide-icon|\[img\]=') { throw "Quedaron referencias antiguas: $path" }
}
# Copias de seguridad de los cuatro archivos, antes de modificar.
foreach ($path in $paths) { Copy-Item -LiteralPath $path -Destination ($path + '.antes-ng-icons.bak') -Force }
foreach ($path in $paths) { [System.IO.File]::WriteAllText((Resolve-Path $path).Path, $changed[$path], $encoding) }
Write-Host 'Migracion aplicada a los cuatro archivos. Copias .antes-ng-icons.bak creadas.'
Write-Host 'Siguiente validacion: npx tsc --noEmit -p tsconfig.app.json'
