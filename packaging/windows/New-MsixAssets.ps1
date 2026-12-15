param(
    [Parameter(Mandatory = $true)]
    [string]$OutputDirectory
)

Add-Type -AssemblyName System.Drawing
New-Item -ItemType Directory -Force $OutputDirectory | Out-Null

function New-Logo {
    param(
        [string]$Path,
        [int]$Width,
        [int]$Height,
        [string]$Text
    )

    $bitmap = New-Object System.Drawing.Bitmap($Width, $Height)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $graphics.Clear([System.Drawing.ColorTranslator]::FromHtml("#2563EB"))

    $brush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
    $fontSize = [Math]::Max(10, [int]($Height * 0.46))
    $font = New-Object System.Drawing.Font("Segoe UI", $fontSize, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
    $format = New-Object System.Drawing.StringFormat
    $format.Alignment = [System.Drawing.StringAlignment]::Center
    $format.LineAlignment = [System.Drawing.StringAlignment]::Center
    $rect = New-Object System.Drawing.RectangleF(0, 0, $Width, $Height)
    $graphics.DrawString($Text, $font, $brush, $rect, $format)

    $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $font.Dispose()
    $brush.Dispose()
    $graphics.Dispose()
    $bitmap.Dispose()
}

New-Logo -Path (Join-Path $OutputDirectory "Square44x44Logo.png") -Width 44 -Height 44 -Text "S"
New-Logo -Path (Join-Path $OutputDirectory "StoreLogo.png") -Width 50 -Height 50 -Text "S"
New-Logo -Path (Join-Path $OutputDirectory "Square150x150Logo.png") -Width 150 -Height 150 -Text "S"
New-Logo -Path (Join-Path $OutputDirectory "Square310x310Logo.png") -Width 310 -Height 310 -Text "S"
New-Logo -Path (Join-Path $OutputDirectory "Wide310x150Logo.png") -Width 310 -Height 150 -Text "Sommeo"
