package com.academic_api.estudiante.features.registrar;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

//Cuerpo recibido por el Endpoint de registrar.
public record RegistrarEstudianteRequest(

        @NotBlank(message = "El carné es obligatorio.")
        @Size(max = 30, message = "El carné admite hasta 30 caracteres.")
        String carne,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 150, message = "El nombre admite hasta 150 caracteres.")
        String nombre,
        
        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "El correo debe tener un formato válido.")
        @Size(max = 254, message = "El correo admite hasta 254 caracteres.")
        String correo
) {
}