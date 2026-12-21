# scripts/consul-init.ps1
# Инициализация общих настроек в Consul KV для всех микросервисов.
# Запускать после того, как контейнер consul поднялся (docker compose up -d consul).
# Пример запуска: powershell -ExecutionPolicy Bypass -File .\scripts\consul-init.ps1

$kv = @{
    "config/application/management.endpoints.web.exposure.include" = "health,info"
    "config/application/logging.level.root" = "INFO"
    "config/application/logging.level.ru.yandex.practicum" = "INFO"

    # Circuit Breaker для notificationClient (accounts, cash, transfer)
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.sliding-window-size" = "10"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.minimum-number-of-calls" = "5"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.failure-rate-threshold" = "50"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.wait-duration-in-open-state" = "10s"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.permitted-number-of-calls-in-half-open-state" = "5"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.ignore-exceptions[0]" = "org.springframework.web.client.HttpClientErrorException"

    # Circuit Breaker для accountsClient (cash, transfer)
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.sliding-window-size" = "20"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.minimum-number-of-calls" = "10"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.failure-rate-threshold" = "60"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.wait-duration-in-open-state" = "30s"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.permitted-number-of-calls-in-half-open-state" = "5"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.ignore-exceptions[0]" = "org.springframework.web.client.HttpClientErrorException"

    # Таймауты
    "config/application/resilience4j.timelimiter.instances.notificationClient.timeout-duration" = "2s"
    "config/application/resilience4j.timelimiter.instances.accountsClient.timeout-duration" = "2s"
}

foreach ($key in $kv.Keys) {
    $url = "http://localhost:8500/v1/kv/$key"
    $body = [System.Text.Encoding]::UTF8.GetBytes($kv[$key])
    Invoke-RestMethod -Method Put -Uri $url -Body $body | Out-Null
    Write-Host "PUT $key = $($kv[$key])"
}

Write-Host "`nПроверка:"
$entries = Invoke-RestMethod "http://localhost:8500/v1/kv/config/application?recurse"
foreach ($entry in $entries) {
    $raw = $entry.Value
    if ($raw -is [byte[]]) {
        $decoded = [System.Text.Encoding]::UTF8.GetString($raw)
    } elseif ($raw) {
        $decoded = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($raw))
    } else {
        $decoded = "<empty>"
    }
    "{0} = {1}" -f $entry.Key, $decoded
}