package ru.yandex.practicum.mybankfront.controller.dto;

import java.time.LocalDate;

public record AccountUpdateRequest(String name, LocalDate birthdate) {}