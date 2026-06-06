package com.socialdashboard.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

@Data
public class RegisterRequest {
    @NotBlank(message = "Il nome è obbligatorio") @Size(min = 2, max = 50)
    private String firstName;
    @NotBlank(message = "Il cognome è obbligatorio") @Size(min = 2, max = 50)
    private String lastName;
    @Email(message = "Formato email non valido") @NotBlank
    private String email;
    @NotBlank @Size(min = 8, message = "La password deve essere almeno 8 caratteri")
    private String password;
    @Past private LocalDate birthDate;
    private String bio;
    private String phoneNumber;
    private String website;
    private String location;
}
