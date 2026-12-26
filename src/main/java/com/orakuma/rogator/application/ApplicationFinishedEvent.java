package com.orakuma.rogator.application;

public record ApplicationFinishedEvent(
    String serviceTitle, String trackingCode, String requestorEmail) {}
