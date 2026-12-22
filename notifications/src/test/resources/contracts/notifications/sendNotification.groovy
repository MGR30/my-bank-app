package contracts.notifications

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Send notification"
    request {
        method POST()
        url "/api/notifications"
        headers {
            contentType applicationJson()
        }
        body([
                message: "Transfer completed"
        ])
    }
    response {
        status OK()
    }
}
