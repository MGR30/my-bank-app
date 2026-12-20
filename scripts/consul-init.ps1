# scripts/consul-init.ps1
# Инициализация общих настроек в Consul KV для всех микросервисов.
# Запускать после того, как контейнер consul поднялся (docker compose up -d consul).
# docker compose up -d consul

$kv = @{
    "config/application/management.endpoints.web.exposure.include" = "health,info"
    "config/application/logging.level.root" = "INFO"
    "config/application/logging.level.ru.yandex.practicum" = "INFO"

    # Circuit Breaker для notificationClient (accounts, cash, transfer)
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.sliding-window-size" = "10"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.failure-rate-threshold" = "50"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.wait-duration-in-open-state" = "10s"
    "config/application/resilience4j.circuitbreaker.instances.notificationClient.permitted-number-of-calls-in-half-open-state" = "5"

    # Circuit Breaker для accountsClient (cash, transfer)
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.sliding-window-size" = "10"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.failure-rate-threshold" = "50"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.wait-duration-in-open-state" = "10s"
    "config/application/resilience4j.circuitbreaker.instances.accountsClient.permitted-number-of-calls-in-half-open-state" = "5"

    # Таймауты (по одному ключу на инстанс, без дублей)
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
Invoke-RestMethod "http://localhost:8500/v1/kv/config/application?recurse" |
    ForEach-Object {
        "{0} = {1}" -f $_.Key, [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($_.Value))
    }