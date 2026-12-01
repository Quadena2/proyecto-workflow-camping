package com.camp_colibri.campamento.service;

import java.time.OffsetDateTime;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.camp_colibri.campamento.dto.response.EventoBandejaWs;
import com.camp_colibri.campamento.dto.response.InstanciaResponse;
import com.camp_colibri.campamento.model.enums.Rol;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificacionWsService {

    private final SimpMessagingTemplate messagingTemplate;

    // Envia eventos STOMP a las bandejas afectadas justo despues de confirmar el COMMIT en PostgreSQL
    public void notificarTransicion(Rol rolAnterior, Rol rolNuevo, InstanciaResponse instancia, String mensaje) {
        ejecutarDespuesDeCommit(() -> {
            OffsetDateTime ahora = OffsetDateTime.now();

            // Avisa a la bandeja anterior para que la tarea desaparezca sin recargar
            if (rolAnterior != null) {
                EventoBandejaWs saliente = new EventoBandejaWs(
                        "TAREA_SALIENTE",
                        instancia.id(),
                        instancia.titulo(),
                        rolAnterior.name(),
                        instancia.procesoCodigo(),
                        instancia.procesoNombre(),
                        instancia.estado().name(),
                        instancia.resultadoFinal(),
                        mensaje,
                        ahora);
                messagingTemplate.convertAndSend("/topic/bandeja/" + rolAnterior.name(), saliente);
            }

            // Avisa a la siguiente bandeja para que la tarea aparezca en tiempo real
            if (rolNuevo != null) {
                EventoBandejaWs entrante = new EventoBandejaWs(
                        "TAREA_ENTRANTE",
                        instancia.id(),
                        instancia.titulo(),
                        rolNuevo.name(),
                        instancia.procesoCodigo(),
                        instancia.procesoNombre(),
                        instancia.estado().name(),
                        instancia.resultadoFinal(),
                        mensaje,
                        ahora);
                messagingTemplate.convertAndSend("/topic/bandeja/" + rolNuevo.name(), entrante);
            } else {
                // Si llego a FIN, notifica tambien a la ventana del CAMPISTA
                EventoBandejaWs fin = new EventoBandejaWs(
                        "INSTANCIA_FINALIZADA",
                        instancia.id(),
                        instancia.titulo(),
                        Rol.CAMPISTA.name(),
                        instancia.procesoCodigo(),
                        instancia.procesoNombre(),
                        instancia.estado().name(),
                        instancia.resultadoFinal(),
                        mensaje,
                        ahora);
                messagingTemplate.convertAndSend("/topic/bandeja/" + Rol.CAMPISTA.name(), fin);
            }

            // Avisa al panel de monitoreo del Admin para refrescar Iniciados, Finalizados y Logs
            EventoBandejaWs eventoAdmin = new EventoBandejaWs(
                    "ACTUALIZAR_ADMIN",
                    instancia.id(),
                    instancia.titulo(),
                    Rol.ADMIN.name(),
                    instancia.procesoCodigo(),
                    instancia.procesoNombre(),
                    instancia.estado().name(),
                    instancia.resultadoFinal(),
                    mensaje,
                    ahora);
            messagingTemplate.convertAndSend("/topic/bandeja/ADMIN", eventoAdmin);
        });
    }

    // Garantiza que el aviso WebSocket solo se envie cuando la transaccion BD ya hizo COMMIT
    private void ejecutarDespuesDeCommit(Runnable accion) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    accion.run();
                }
            });
        } else {
            accion.run();
        }
    }
}
