package com.alexu.cse223.labyrinth.api.dto;

public record ErrorDTO(
    int status,                    
    String error, 
    String message) {}
