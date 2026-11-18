package com.orders.alba.app.clients.infrastructure.controller

import com.orders.alba.app.clients.application.dto.ClientPurchaseHistoryResponse
import com.orders.alba.app.clients.application.dto.ClientResponse
import com.orders.alba.app.clients.application.dto.ClientSummaryResponse
import com.orders.alba.app.clients.application.dto.CreateClientRequest
import com.orders.alba.app.clients.application.service.ClientService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/clients")
class ClientController(
    private val clientService: ClientService
) {

    @GetMapping
    fun listClients(
        @RequestParam(required = false) q: String?
    ): List<ClientResponse> {
        return if (q.isNullOrBlank()) {
            clientService.list()
        } else {
            clientService.search(q)
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createClient(@Valid @RequestBody request: CreateClientRequest): ClientResponse {
        return clientService.create(request)
    }

    @PutMapping("/{id}")
    fun updateClient(
        @PathVariable id: String,
        @Valid @RequestBody request: CreateClientRequest
    ): ClientResponse {
        return clientService.update(id, request)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteClient(@PathVariable id: String) {
        clientService.delete(id)
    }

    @GetMapping("/{id}/purchase-history")
    fun getPurchaseHistory(@PathVariable id: String): ClientPurchaseHistoryResponse {
        return clientService.getPurchaseHistory(id)
    }

    @GetMapping("/summary")
    fun getSummary(): List<ClientSummaryResponse> {
        return clientService.getSummary()
    }
}
