$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$login = Invoke-RestMethod -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"carlos.melo@tap.pt","password":"password123"}' -WebSession $session
Write-Host "Login: $($login | ConvertTo-Json)"
$tools = Invoke-RestMethod -Uri "http://localhost:8080/tools" -WebSession $session
Write-Host "Total tools: $($tools.Count)"
if ($tools.Count -gt 0) {
    Write-Host "=== First tool fields ==="
    $tools[0] | ConvertTo-Json -Depth 3
    Write-Host "=== Status counts ==="
    $tools | Group-Object -Property status | Select-Object Name, Count
    $tools | Group-Object -Property currentStatus | Select-Object Name, Count
}
