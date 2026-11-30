package com.fca.calidad.unitcrud;

import com.fca.calidad.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.calidad.unitcrud.modelo.Usuario;
import com.fca.calidad.unitcrud.servicio.UsuarioServicio;

public class App {

    public static void main(String[] args) {

        // 1. Crear el DAO (conexión real a MySQL)
        DAOUsuarioMySQL dao = new DAOUsuarioMySQL();

        // 2. Crear el servicio pasándole el DAO
        UsuarioServicio servicio = new UsuarioServicio(dao);

        // 3. Datos del nuevo usuario
        String nombre   = "Juan Pérez";
        String email    = "juan@example.com";
        String password = "segura123";

        // 4. Llamar a createUser (incluye validaciones y el INSERT)
        Usuario creado = servicio.createUser(nombre, email, password);

        // 5. Mostrar resultado
        if (creado != null) {
            System.out.println("✅ Usuario creado exitosamente:");
            System.out.println("   ID       : " + creado.getId());
            System.out.println("   Nombre   : " + creado.getNombre());
            System.out.println("   Email    : " + creado.getEmail());
        } else {
            System.out.println("❌ No se pudo crear el usuario (datos inválidos o email ya registrado).");
        }
    }
}

