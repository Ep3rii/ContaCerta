<#
.SYNOPSIS
  Salva a planilha de teste da importação pelo próprio Microsoft Excel, em .xlsx e .xls (T084).

.DESCRIPTION
  Rode depois de `node scripts/gerar-fixtures.mjs`. Abre importacao-sheetjs.xlsx no Excel (automação COM) e
  salva como:
    - importacao-excel.xlsx  (formato do Excel: strings compartilhadas, estilos de data)
    - importacao-excel.xls   (Excel 97-2003, BIFF8)
  Requer o Excel instalado. Os arquivos gerados são versionados; só é preciso rodar de novo se a planilha
  de teste mudar.

  Privacidade: o Excel grava o nome de quem salvou e o caminho da pasta. O script pede ao Excel para remover
  as informações pessoais, apaga o caminho (absPath) e o "modificado por" de dentro do .xlsx e confere os
  bytes dos dois arquivos; se ainda houver nome de usuário ou caminho local, apaga o arquivo e falha.
#>
$ErrorActionPreference = "Stop"
$pasta = Resolve-Path (Join-Path $PSScriptRoot "..\data\src\test\resources\fixtures")
$origem = Join-Path $pasta "importacao-sheetjs.xlsx"
$xlsx = Join-Path $pasta "importacao-excel.xlsx"
$xls = Join-Path $pasta "importacao-excel.xls"

$excel = New-Object -ComObject Excel.Application
$excel.Visible = $false
$excel.DisplayAlerts = $false
try {
  $livro = $excel.Workbooks.Open($origem)
  $livro.RemovePersonalInformation = $true
  $livro.SaveAs($xlsx, 51)  # xlOpenXMLWorkbook
  $livro.SaveAs($xls, 56)   # xlExcel8 (BIFF8)
  $livro.Close($false)
} finally {
  $excel.Quit()
  [System.Runtime.InteropServices.Marshal]::ReleaseComObject($excel) | Out-Null
}

# Remove do .xlsx o caminho local (x15ac:absPath) e os nomes de autor.
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($xlsx, "Update")
try {
  foreach ($nome in @("xl/workbook.xml", "docProps/core.xml")) {
    $entrada = $zip.GetEntry($nome)
    if ($null -eq $entrada) { continue }
    $leitor = New-Object System.IO.StreamReader($entrada.Open(), [System.Text.Encoding]::UTF8)
    $xml = $leitor.ReadToEnd()
    $leitor.Close()
    $xml = [regex]::Replace($xml, '<mc:AlternateContent[^>]*><mc:Choice Requires="x15"><x15ac:absPath[^>]*/></mc:Choice></mc:AlternateContent>', '')
    $xml = [regex]::Replace($xml, '<x15ac:absPath[^>]*/>', '')
    $xml = [regex]::Replace($xml, '<cp:lastModifiedBy>[^<]*</cp:lastModifiedBy>', '')
    $xml = [regex]::Replace($xml, '<dc:creator>[^<]*</dc:creator>', '')
    $entrada.Delete()
    $nova = $zip.CreateEntry($nome)
    $escritor = New-Object System.IO.StreamWriter($nova.Open(), (New-Object System.Text.UTF8Encoding($false)))
    $escritor.Write($xml)
    $escritor.Close()
  }
} finally {
  $zip.Dispose()
}

# Confere que não sobrou nome de usuário nem caminho local (Windows-1252, UTF-16 e XML descompactado).
$proibidos = @([Environment]::UserName, (Split-Path $HOME -Leaf), ("Users" + [char]92))
$infoOffice = Get-ItemProperty "HKCU:\Software\Microsoft\Office\Common\UserInfo" -ErrorAction SilentlyContinue
if ($infoOffice -and $infoOffice.UserName) {
  $proibidos += $infoOffice.UserName.Split(" ") | Where-Object { $_.Length -ge 4 }
}
foreach ($arquivo in @($xlsx, $xls)) {
  $bytes = [System.IO.File]::ReadAllBytes($arquivo)
  $textos = @([System.Text.Encoding]::GetEncoding(1252).GetString($bytes), [System.Text.Encoding]::Unicode.GetString($bytes))
  if ($arquivo.EndsWith(".xlsx")) {
    $z = [System.IO.Compression.ZipFile]::OpenRead($arquivo)
    foreach ($e in $z.Entries) {
      $r = New-Object System.IO.StreamReader($e.Open())
      $textos += $r.ReadToEnd()
      $r.Close()
    }
    $z.Dispose()
  }
  foreach ($p in ($proibidos | Where-Object { $_ })) {
    foreach ($t in $textos) {
      if ($t.IndexOf($p, [StringComparison]::OrdinalIgnoreCase) -ge 0) {
        Remove-Item $arquivo
        throw "Dado pessoal encontrado em $(Split-Path $arquivo -Leaf); arquivo apagado."
      }
    }
  }
}
Write-Host "Planilhas salvas pelo Excel, sem dados pessoais."
