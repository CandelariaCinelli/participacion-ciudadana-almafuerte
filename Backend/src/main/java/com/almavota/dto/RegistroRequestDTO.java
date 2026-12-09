package com.almavota.dto;

import com.almavota.validation.CorreoElectronico;
import com.almavota.validation.PasswordSegura;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegistroRequestDTO {
    @NotBlank(message = "Ingresá tu nombre.")
    @Size(max = 255, message = "El nombre es demasiado largo.")
    private String nombre;

    @NotBlank(message = "Ingresá tu documento.")
    @Size(max = 20, message = "El documento es demasiado largo.")
    private String dni;

    @NotBlank(message = CorreoElectronico.MENSAJE)
    @Size(max = 254, message = CorreoElectronico.MENSAJE)
    @Email(message = CorreoElectronico.MENSAJE)
    @Pattern(regexp = CorreoElectronico.PATRON, message = CorreoElectronico.MENSAJE)
    private String email;

    @NotBlank(message = "Ingresá una contraseña.")
    @PasswordSegura
    private String password;

    public void setEmail(String email) {
        this.email = CorreoElectronico.normalizar(email);
    }
}
