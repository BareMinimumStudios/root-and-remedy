# Use the same gameplay files locally and stop decoding offscreen animations.
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$output = New-Item -ItemType Directory -Force -Path "$root/build/branding"
$header = @"
<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Root &amp; Remedy · Storefront preview</title>
<style>body{background:#121f19;color:#e2e6d7;font:17px/1.65 "Segoe UI",sans-serif;margin:0 auto;max-width:1080px;padding:2vw 3vw 5em}h2{font:700 1.8em Georgia;color:#f0e3c6;margin:1.7em auto .6em}p,ol,h2,table{max-width:820px;margin-left:auto;margin-right:auto}p:first-child{max-width:none}img{max-width:100%;vertical-align:middle}strong{color:#f0e3c6}a{color:#bbdc91}td,th{padding:.45em .9em;text-align:left;border-bottom:1px solid #45604b}table{border-collapse:collapse;width:100%}code{overflow-wrap:anywhere}a:focus-visible{outline:2px solid #bbdc91}img[data-animation]{aspect-ratio:16/9}img[data-animation]:not([src]){visibility:hidden}</style><body>
"@
$body = (ConvertFrom-Markdown -Path "$root/README.md").Html
$body = $body.Replace('src="docs/','src="../../docs/').Replace('href="docs/','href="../../docs/').Replace('href="LICENSE','href="../../LICENSE').Replace('href="THIRD_PARTY','href="../../THIRD_PARTY')
$footer = @"
<script>
if ('IntersectionObserver' in window) {
    const observer = new IntersectionObserver(entries => {
        for (const entry of entries) {
            const image = entry.target;
            if (entry.isIntersecting) image.src = image.dataset.animation;
            else image.removeAttribute('src');
        }
    }, {rootMargin: '120px 0px'});
    for (const image of document.querySelectorAll('img[loading="lazy"]')) {
        image.dataset.animation = image.getAttribute('src');
        observer.observe(image);
    }
}
</script>
</body></html>
"@
[IO.File]::WriteAllText((Join-Path $output.FullName 'preview.html'), $header + $body + $footer)
