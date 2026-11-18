package com.orders.alba.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class AlbaApplication

fun main(args: Array<String>) {
	runApplication<AlbaApplication>(*args)
}
