// keycloak-js carga silent-check-sso.html en un iframe oculto para saber si ya hay sesión.
// Va en un archivo aparte porque la Content-Security-Policy no permite scripts en línea.
parent.postMessage(location.href, location.origin);
