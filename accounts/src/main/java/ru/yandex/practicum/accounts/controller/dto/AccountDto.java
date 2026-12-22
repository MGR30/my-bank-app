package ru.yandex.practicum.accounts.controller.dto;

public record AccountDto(String login, String name, String birthdate, int sum) {
}