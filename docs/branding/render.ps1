param([string]$Capture = "$PSScriptRoot/rack.png")
Add-Type -AssemblyName System.Drawing
$dir=$PSScriptRoot
function Paint-Box($x,$y,$w,$h,$color){
 $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml('#'+$color))
 $g.FillRectangle($brush,$x,$y,$w,$h)
 $brush.Dispose()
}
function Set-Lettering($line,$size,$style,$cx,$cy,$color){
 $path=[Drawing.Drawing2D.GraphicsPath]::new()
 $font=[Drawing.FontFamily]::new('Georgia')
 $path.AddString($line,$font,[int]$style,$size,[Drawing.PointF]::new(0,0),[Drawing.StringFormat]::GenericTypographic)
 $bounds=$path.GetBounds()
 $g.TranslateTransform(($cx-$bounds.X-$bounds.Width/2),($cy-$bounds.Y-$bounds.Height/2))
 $brush=[Drawing.SolidBrush]::new([Drawing.ColorTranslator]::FromHtml('#'+$color))
 $g.FillPath($brush,$path)
 $g.ResetTransform()
 $brush.Dispose()
 $path.Dispose()
 $font.Dispose()
}
$ink='16271F'
$frame='3B5141'
$ivory='F0E3C6'
$shade='C4B494'
$moss='82AB62'
$leaf='B3D77B'
$stem='547F49'
function Draw-Emblem($left,$top,$scale,$tile){
 $g.TranslateTransform($left,$top)
 $g.ScaleTransform($scale,$scale)
 if($tile){
    Paint-Box 0 0 32 32 $ink
    Paint-Box 1 1 30 30 $frame
    Paint-Box 2 2 28 28 $ink
 }
 # Stone pestle
 foreach($j in 0..7){
    Paint-Box (22-$j) (6+$j) 4 3 $shade
    Paint-Box (22-$j) (6+$j) 3 2 $ivory
 }
 Paint-Box 23 5 3 3 $ivory
 Paint-Box 26 6 1 2 $shade
 Paint-Box 23 8 3 1 $shade
 # Two leaves on a forked stem
 Paint-Box 7 7 5 4 $moss
 Paint-Box 8 10 5 2 $moss
 Paint-Box 11 9 3 4 $moss
 Paint-Box 7 7 4 1 $leaf
 Paint-Box 7 8 1 2 $leaf
 Paint-Box 9 9 1 1 $stem
 Paint-Box 10 10 2 1 $stem
 Paint-Box 11 11 2 1 $stem
 Paint-Box 12 12 2 2 $stem
 Paint-Box 14 13 2 3 $moss
 Paint-Box 16 6 3 3 $leaf
 Paint-Box 15 7 3 3 $leaf
 Paint-Box 15 9 2 3 $moss
 Paint-Box 14 11 2 2 $moss
 Paint-Box 5 12 1 1 $leaf
 Paint-Box 15 13 3 1 $ivory
 Paint-Box 18 13 2 1 $shade
 Paint-Box 20 13 1 1 $stem
 Paint-Box 9 14 14 1 $stem
 Paint-Box 10 14 3 1 $leaf
 Paint-Box 13 14 3 1 $moss
 Paint-Box 19 14 4 1 $moss
 Paint-Box 21 13 2 1 $moss
 # Rolled lip, bowl and foot
 Paint-Box 5 15 22 3 $ivory
 Paint-Box 7 18 18 2 $shade
 Paint-Box 7 19 18 2 $ivory
 Paint-Box 8 21 16 1 $ivory
 Paint-Box 9 22 14 1 $ivory
 Paint-Box 11 23 10 1 $ivory
 Paint-Box 12 24 8 1 $shade
 Paint-Box 10 25 12 1 $ivory
 Paint-Box 9 26 14 1 $shade
 $g.ResetTransform()
}
foreach($tile in @($true,$false)){
 $bmp=[Drawing.Bitmap]::new(512,512)
 $g=[Drawing.Graphics]::FromImage($bmp)
 Draw-Emblem 0 0 16 $tile
 $name=if($tile){'icon'}else{'emblem'}
 $bmp.Save("$dir/$name.png",[Drawing.Imaging.ImageFormat]::Png)
 $g.Dispose()
 $bmp.Dispose()
}
$bmp=[Drawing.Bitmap]::new(1800,600)
$g=[Drawing.Graphics]::FromImage($bmp)
Paint-Box 0 0 1800 600 $ink
Paint-Box 18 18 1764 564 $frame
Paint-Box 20 20 1760 560 $ink
Paint-Box 27 27 1746 546 '273A2D'
Paint-Box 29 29 1742 542 $ink
Draw-Emblem 447 75 4 $true
Paint-Box 189 388 645 3 '83A564'
$g.SmoothingMode=[Drawing.Drawing2D.SmoothingMode]::AntiAlias
Set-Lettering 'Root & Remedy' 106 1 511 307 $ivory
Set-Lettering 'Hands-on herbalism for Minecraft' 37 0 511 443 'C6CFAC'
Paint-Box 1015 40 746 521 '728E5A'
if($Capture){
 $img=[Drawing.Image]::FromFile($Capture)
 $g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
 $g.DrawImage($img,[Drawing.Rectangle]::new(1019,43,738,515),[Drawing.Rectangle]::new(235,28,1450,1012),[Drawing.GraphicsUnit]::Pixel)
 $img.Dispose()
}
$bmp.Save("$dir/banner.png",[Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()

Copy-Item "$dir/icon.png" "$dir/../../src/main/resources/assets/rootandremedy/icon.png" -Force


# Export at display size so storefronts can use the PNGs without HTML scaling.
foreach($key in @('modrinth','curseforge','guide','source','community')){
 $width=@{modrinth=126;curseforge=145;guide=97;source=108;community=144}[$key]
 $bmp=[Drawing.Bitmap]::new($width,30)
 $g=[Drawing.Graphics]::FromImage($bmp)
 Paint-Box 0 0 $width 30 $ink
 Paint-Box 0 0 30 30 $frame
 $glyph=@{
  modrinth=@('001111100','011000110','110111011','101100101','101011101','001010101','110111011','011000110','001111100')
  curseforge=@('111111111','011111111','001111110','000111100','000111000','001111100','011001110','110000111','000000000')
  guide=@('000000000','111101111','100111001','100010001','100010001','100010001','111010111','000111000','000000000')
  source=@('000000000','000001000','001001100','010010010','100010001','010010010','001100100','000100000','000000000')
  community=@('000000000','111111111','100000001','101010101','100000001','111101111','001110000','001100000','000000000')
 }[$key]
 for($i=0;$i -lt 9;$i++){
    for($j=0;$j -lt 9;$j++){
        if($glyph[$i][$j] -eq '1'){Paint-Box (6+2*$j) (6+2*$i) 2 2 $leaf}
    }
 }
 $g.SmoothingMode=[Drawing.Drawing2D.SmoothingMode]::AntiAlias
 Set-Lettering ($key.ToUpperInvariant()) 12 1 (($width+30)/2) 15 $ivory
 $bmp.Save("$dir/$key.png",[Drawing.Imaging.ImageFormat]::Png)
 $g.Dispose()
 $bmp.Dispose()
}
