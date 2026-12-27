package com.fortest.myorders.customer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomerRequest{
        @NotBlank
        String firstName;

        @NotBlank
        String lastName;

        @NotBlank
        @Email
        String email;
}