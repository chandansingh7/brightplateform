package com.brightsso.identity.service;

public record UpdateGroupCommand(
        String name,
        String description
) {
}
