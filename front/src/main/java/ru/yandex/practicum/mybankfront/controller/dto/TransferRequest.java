package ru.yandex.practicum.mybankfront.controller.dto;

public record TransferRequest(String login, int value, String requestId) {}