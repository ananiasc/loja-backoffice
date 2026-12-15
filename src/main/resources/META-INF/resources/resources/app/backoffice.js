function alternarMenu() {
  document.body.classList.toggle('menu-alternado');
}

document.addEventListener('DOMContentLoaded', function () {
  document.querySelectorAll('[data-alternar-menu]').forEach(function (elemento) {
    elemento.addEventListener('click', alternarMenu);
  });
});
