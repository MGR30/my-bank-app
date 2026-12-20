package contracts.cash

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Deposit cash"
    request {
        method POST()
        url "/api/cash"
        headers {
            contentType applicationJson()
        }
        body([
                value: 100,
                action: "PUT"
        ])
    }
    response {
        status OK()
    }
}