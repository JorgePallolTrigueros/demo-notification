package com.shoppingcart.notification.dao.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

// Solo hace falta la clave de la cuenta administrada por el servicio de usuarios.
@Getter
@Setter
@Immutable
@Entity
@Table(name = "user")
public class UserEntity {
    @Id
    private String email;
}
