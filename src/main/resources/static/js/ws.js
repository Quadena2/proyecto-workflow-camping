// Conecta por WebSocket (SockJS + STOMP) al canal /topic/bandeja/{ROL}
function conectarBandejaWs(rol, alRecibirEvento) {
    const indicador = document.getElementById("ws-estado");

    function conectar() {
        const socket = new SockJS("/ws");
        const stomp = Stomp.over(socket);
        // Desactiva logs tecnicos de STOMP en consola
        stomp.debug = null;

        stomp.connect({}, function () {
            if (indicador) indicador.textContent = "En vivo (" + rol + ")";
            // Suscripcion al canal del rol actual
            stomp.subscribe("/topic/bandeja/" + rol, function (frame) {
                const evento = JSON.parse(frame.body);
                if (alRecibirEvento) {
                    alRecibirEvento(evento);
                }
            });
        }, function () {
            // Si se cae la conexion, reintenta en 4 segundos
            if (indicador) indicador.textContent = "Reconectando...";
            setTimeout(conectar, 4000);
        });
    }

    conectar();
}
