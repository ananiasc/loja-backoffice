function alternarMenu() {
  document.body.classList.toggle('menu-alternado');
}

function abrirAbaComErro() {
  if (!window.PrimeFaces || !PrimeFaces.widget || !PrimeFaces.widget.TabView) {
    return;
  }
  Object.values(PrimeFaces.widgets).forEach(function (widget) {
    if (!(widget instanceof PrimeFaces.widget.TabView) || !widget.jq || !widget.jq.closest('body').length) {
      return;
    }
    var paineis = widget.panelContainer.children('.ui-tabs-panel');
    var ativa = paineis.filter(':not(.ui-helper-hidden)');
    if (ativa.find('.ui-message-error, .ui-state-error').length) {
      return;
    }
    var comErro = paineis.filter(function () {
      return $(this).find('.ui-message-error, .ui-state-error').length > 0;
    }).first();
    if (comErro.length) {
      widget.select(paineis.index(comErro));
    }
  });
}

function fecharMenuDoItem(evento) {
  var item = evento.target.closest('.ui-menu-dynamic .ui-menuitem-link');
  if (!item || !window.PrimeFaces) {
    return;
  }
  var menu = item.closest('.ui-menu-dynamic');
  var botao = PrimeFaces.getWidgetById(menu.id.replace(/_menu$/, ''));
  if (botao && typeof botao.hide === 'function') {
    botao.hide();
  }
  item.blur();
}

document.addEventListener('DOMContentLoaded', function () {
  document.addEventListener('click', fecharMenuDoItem);
  document.querySelectorAll('[data-alternar-menu]').forEach(function (elemento) {
    elemento.addEventListener('click', alternarMenu);
  });
  if (window.jQuery) {
    jQuery(document).on('pfAjaxComplete', abrirAbaComErro);
  }
});
