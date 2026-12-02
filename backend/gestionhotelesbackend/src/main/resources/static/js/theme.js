// =====================================================================
//  Modo claro / oscuro - Rinconcito Marino
//  Pone data-theme="dark" en <html> y recuerda la eleccion en localStorage.
//  Cualquier boton con el atributo data-theme-toggle cambia el tema.
//  Se carga en el <head> para que la pagina no "parpadee" en blanco.
// =====================================================================
(function () {
  var KEY = 'rinconcito-tema';

  function leer() {
    try { return localStorage.getItem(KEY) === 'dark' ? 'dark' : 'light'; } catch (e) { return 'light'; }
  }

  function aplicar(tema) {
    document.documentElement.setAttribute('data-theme', tema);
    var botones = document.querySelectorAll('[data-theme-toggle]');
    for (var i = 0; i < botones.length; i++) {
      botones[i].innerHTML = tema === 'dark' ? '<i class="bi bi-sun"></i>' : '<i class="bi bi-moon-stars"></i>';
      botones[i].title = tema === 'dark' ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro';
    }
  }

  aplicar(leer());

  document.addEventListener('DOMContentLoaded', function () {
    aplicar(leer());
    document.addEventListener('click', function (e) {
      var boton = e.target.closest('[data-theme-toggle]');
      if (!boton) return;
      var nuevo = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
      try { localStorage.setItem(KEY, nuevo); } catch (err) { /* sin almacenamiento */ }
      aplicar(nuevo);
    });
  });
})();
