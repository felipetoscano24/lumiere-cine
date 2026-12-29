package com.uade.tpo.demo.service;

import com.uade.tpo.demo.entity.Orden;
import com.uade.tpo.demo.entity.dto.NuevaFuncionMail;

public interface MailService {

    // Manda el detalle de la compra y el QR al mail indicado. Si no se puede, tira IllegalStateException
    // con un mensaje para el usuario.
    void enviarConfirmacionCompra(Orden orden, String destinatario);

    // Avisa que hay una nueva funcion de una pelicula favorita. Tambien es asincrono y no lanza errores.
    void enviarNuevaFuncionFavorita(NuevaFuncionMail datos);
}
