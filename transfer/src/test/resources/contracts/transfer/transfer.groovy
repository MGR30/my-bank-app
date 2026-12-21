package contracts.transfer

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Transfer money between accounts"
    request {
        method POST()
        url "/api/transfer"
        headers {
            contentType applicationJson()
        }
        body([
                login: "petrov",
                value: 100
        ])
    }
    response {
        status OK()
        headers {
            contentType applicationJson()
        }
        body([
                status: "ok"
        ])
    }
}