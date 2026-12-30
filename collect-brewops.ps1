$project = "C:\Users\rajhe\Desktop\brewops-ai"
$output = Join-Path $env:TEMP "BrewOps_COMPLETE_BACKEND_FRONTEND.txt"

$skip = '\\(node_modules|target|dist|build|\.git|\.idea|\.vscode|coverage|\.next|\.vite|__pycache__|venv)\\'

$extensions = @(
    ".java",".xml",".properties",".yml",".yaml",
    ".json",".ts",".tsx",".js",".jsx",
    ".css",".scss",".html",".sql",".md",".txt",".config"
)

$folders = @("backend","frontend")

"BREWOPS AI - BACKEND AND FRONTEND SOURCE" | Set-Content $output

foreach ($folder in $folders) {
    $folderPath = Join-Path $project $folder

    "`n========== $folder STRUCTURE ==========" | Add-Content $output

    Get-ChildItem $folderPath -Recurse -Force |
        Where-Object { $_.FullName -notmatch $skip } |
        ForEach-Object {
            $_.FullName.Replace($project + "\", "")
        } | Add-Content $output

    "`n========== $folder SOURCE CODE ==========" | Add-Content $output

    Get-ChildItem $folderPath -Recurse -File -Force |
        Where-Object {
            $_.FullName -notmatch $skip -and
            $extensions -contains $_.Extension.ToLower()
        } |
        Sort-Object FullName |
        ForEach-Object {
            "`n========== FILE: $($_.FullName) ==========" | Add-Content $output
            Get-Content $_.FullName -Raw | Add-Content $output
        }
}

$content = [System.IO.File]::ReadAllText($output)
Set-Clipboard -Value $content

Write-Host "SUCCESS - Collection completed!" -ForegroundColor Green
Write-Host "File size: $((Get-Item $output).Length / 1MB) MB"
Write-Host "Clipboard copy completed."
