package com.academic_api.curso.features.registrar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

//Cuerpo JSON recibido por el Endpoint de registrar. 
public record RegistrarCursoRequest(

        @NotBlank(message = "El código es obligatorio.")
        @Size(max = 30, message = "El código admite hasta 30 caracteres.")
        String codigo,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 150, message = "El nombre admite hasta 150 caracteres.")
        String nombre,
        
        @NotNull(message = "La capacidad es obligatoria.")
        @Positive(message = "La capacidad debe ser mayor que cero.")
        Integer capacidad
) {
}