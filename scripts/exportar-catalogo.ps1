# Exporta solo el catalogo (peliculas, salas, butacas, kiosco y descuentos) de la base local.
# No incluye usuarios, compras ni carritos. Uso: .\scripts\exportar-catalogo.ps1
$dump = (Get-Command mysqldump -ErrorAction SilentlyContinue).Source
if (-not $dump) {
    $dump = (Get-ChildItem "C:\Program Files\MySQL" -Recurse -Filter mysqldump.exe -ErrorAction SilentlyContinue |
        Select-Object -First 1).FullName
}
if (-not $dump) { Write-Error "No se encontro mysqldump."; exit 1 }

& $dump -u root -p --default-character-set=utf8mb4 --set-gtid-purged=OFF --no-tablespaces `
    --skip-add-locks --skip-disable-keys --skip-lock-tables --skip-triggers `
    --result-file=catalogo.sql cine pelicula sala asiento categoria producto imagen_producto codigo_descuento

if ($LASTEXITCODE -eq 0) { Write-Host "Listo: catalogo.sql" }
