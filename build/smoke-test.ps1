# End-to-end smoke test for Zekun Test Platform (not shipped; build-time verification only)
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = 'Stop'
$b = 'http://localhost:8080'
$pass = 0; $fail = 0

function Call($method, $path, $body) {
    $p = @{ Uri = "$b$path"; Method = $method; UseBasicParsing = $true; TimeoutSec = 20 }
    if ($null -ne $body) {
        $p.Body = [System.Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 8 -Compress))
        $p.ContentType = 'application/json; charset=utf-8'
    }
    try {
        $resp = Invoke-WebRequest @p
        $txt = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
        return @{ status = [int]$resp.StatusCode; data = ($txt | ConvertFrom-Json) }
    } catch {
        $r = $_.Exception.Response
        if ($null -eq $r) { return @{ status = 0; data = @{ code = -1; message = $_.Exception.Message } } }
        $sr = New-Object System.IO.StreamReader($r.GetResponseStream(), [System.Text.Encoding]::UTF8)
        $txt = $sr.ReadToEnd()
        return @{ status = [int]$r.StatusCode; data = ($txt | ConvertFrom-Json) }
    }
}
function Check($name, $cond, $detail) {
    if ($cond) { $script:pass++; "PASS  $name" } else { $script:fail++; "FAIL  $name :: $detail" }
}

# 1.  FD + FC
$fd = Call POST '/api/design/features' @{ name = 'Order Center'; owner = 'Zekun'; description = 'E2E' }
Check 'create FD' ($fd.data.code -eq 0) $fd.status
$fc = Call POST '/api/design/features' @{ name = 'Place Order'; parentId = $fd.data.data }
Check 'create FC' ($fc.data.code -eq 0) $fc.status
# 2.  FD 
$bad = Call POST '/api/design/cases' @{ featureId = $fd.data.data; name = 'x'; steps = @(@{ action = 'a'; expected = 'b' }) }
Check 'case on FD rejected' ($bad.status -eq 400) $bad.status
# 3.  + 
$nostep = Call POST '/api/design/cases' @{ featureId = $fc.data.data; name = 'x'; steps = @() }
Check 'case without steps rejected' ($nostep.status -eq 400) $nostep.status
$c1 = Call POST '/api/design/cases' @{ featureId = $fc.data.data; name = 'Order fails when balance low'; priority = 'P0'; precondition = 'balance 0'; steps = @(@{ action = 'Submit order'; expected = 'Balance error' }, @{ action = 'Check status'; expected = 'Cancelled' }) }
Check 'create case' ($c1.data.code -eq 0) $c1.status
$c2 = Call POST '/api/design/cases' @{ featureId = $fc.data.data; name = 'Pay success redirect'; priority = 'P1'; steps = @(@{ action = 'Pay'; expected = 'Success page' }) }
# 4. 
$plan = Call POST '/api/execute/plans' @{ name = 'E2E Plan'; startDate = '2026-12-01'; endDate = '2026-12-10' }
Check 'create plan' ($plan.data.code -eq 0) $plan.status
$imp0 = Call POST "/api/execute/plans/$($plan.data.data)/cases" @{ caseIds = @($c1.data.data); owner = 'Alice' }
Check 'unapproved import rejected' ($imp0.status -eq 400) $imp0.status
# 5. 
$null = Call POST "/api/design/cases/$($c1.data.data)/approve" $null
$null = Call POST "/api/design/cases/$($c2.data.data)/approve" $null
$imp = Call POST "/api/execute/plans/$($plan.data.data)/cases" @{ caseIds = @($c1.data.data, $c2.data.data); owner = 'Alice' }
Check 'import 2 cases' ($imp.data.data -eq 2) $imp.data.data
$imp2 = Call POST "/api/execute/plans/$($plan.data.data)/cases" @{ caseIds = @($c1.data.data, $c2.data.data) }
Check 'duplicate import rejected' ($imp2.status -eq 400) $imp2.status
# 6.  + 
$detail = Call GET "/api/execute/plans/$($plan.data.data)/cases" $null
$pc1 = ($detail.data.data.cases | Where-Object { $_.caseName -eq 'Order fails when balance low' }).id
$pc2 = ($detail.data.data.cases | Where-Object { $_.caseName -eq 'Pay success redirect' }).id
$r1 = Call POST "/api/execute/plans/$($plan.data.data)/cases/$pc1/result" @{ result = 'PASS'; remark = '' }
Check 'execute PASS' ($r1.data.code -eq 0) $r1.status
$r2 = Call POST "/api/execute/plans/$($plan.data.data)/cases/$pc2/result" @{ result = 'FAIL'; remark = 'blank page' }
Check 'execute FAIL auto defect' ($r2.data.data -like 'ZK-*') $r2.data.data
$r2b = Call POST "/api/execute/plans/$($plan.data.data)/cases/$pc2/result" @{ result = 'FAIL'; remark = 'still failing' }
Check 'reuse active defect' ($r2b.data.data -eq $r2.data.data) $r2b.data.data
$badRes = Call POST "/api/execute/plans/$($plan.data.data)/cases/$pc1/result" @{ result = 'WHATEVER' }
Check 'illegal result rejected' ($badRes.status -eq 400) $badRes.status
# 7. 
$defects = Call GET "/api/defects?state=Open" $null
$def = ($defects.data.data | Where-Object { $_.no -eq $r2.data.data })
$illegal = Call POST "/api/defects/$($def.id)/transit" @{ targetState = 'Regression Test'; comment = 'x' }
Check 'illegal transition rejected' ($illegal.status -eq 400) $illegal.status
foreach ($s in @('Accepted', 'Fixed', 'Regression Test', 'Closed')) {
    $t = Call POST "/api/defects/$($def.id)/transit" @{ targetState = $s; comment = "to $s" }
    Check "transit -> $s" ($t.data.code -eq 0) $t.status
}
$dv = Call GET "/api/defects/$($def.id)" $null
Check 'history recorded (5 rows)' ($dv.data.data.history.Count -eq 5) $dv.data.data.history.Count
# 8. 
$rep = Call POST "/api/reports/plans/$($plan.data.data)" $null
Check 'generate report' ($rep.data.code -eq 0) $rep.status
$rv = Call GET "/api/reports/$($rep.data.data)" $null
Check 'report verdict CONDITIONAL_PASS' ($rv.data.data.verdict -eq 'CONDITIONAL_PASS') $rv.data.data.verdict
# 9. 
$cl = Call POST "/api/execute/plans/$($plan.data.data)/close" $null
Check 'close plan' ($cl.data.code -eq 0) $cl.status
$after = Call POST "/api/execute/plans/$($plan.data.data)/cases/$pc1/result" @{ result = 'PASS' }
Check 'closed plan rejects result' ($after.status -eq 400) $after.status
# 10. 
$del = Call DELETE "/api/design/features/$($fc.data.data)" $null
Check 'feature with cases protected' ($del.status -eq 400) $del.status
# 11. 
$page = Invoke-WebRequest -Uri "$b/" -UseBasicParsing
Check 'index.html served' ($page.StatusCode -eq 200 -and $page.Content -match 'Zekun Test Platform') $page.StatusCode

""; "RESULT pass=$pass fail=$fail"
