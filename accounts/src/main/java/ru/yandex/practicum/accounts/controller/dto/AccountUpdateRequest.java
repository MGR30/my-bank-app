package ru.yandex.practicum.accounts.controller.dto;

import java.time.LocalDate;

public record AccountUpdateRequest(String name, LocalDate birthdate) {
}