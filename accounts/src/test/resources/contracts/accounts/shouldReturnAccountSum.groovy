package contracts.accounts

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Return account sum by login"
    request {
        method GET()
        urlPath("/api/accounts/ivanov/sum")
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body([
                sum: 1000
        ])
    }
}