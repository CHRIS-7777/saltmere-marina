$(function () {
  $('.menu').on('click', function () {
    var open = $('#nav').toggleClass('open').hasClass('open');
    $(this).attr('aria-expanded', open);
  });

  function fits() {
    $.getJSON('/api/v2/berths', { length: $('#length').val() || 0, beam: $('#beam').val() || 0 }, function (data) {
      $('.plan .pontoon .slot').removeClass('fit');
      $.each(data.berths, function (i, b) { $('.slot[data-code="' + b.code + '"]').addClass('fit'); });
      $('#found').text(data.berths.length === 1 ? '1 free berth fits.' : data.berths.length + ' free berths fit.');
    });
  }
  $('#finder').on('submit', function (e) { e.preventDefault(); fits(); });
  if ($('#finder').length) {
    $.getJSON('/api/v2/session', function () { fits(); });
  }

  $('.cam img').on('error', function () { $(this).closest('.cam').addClass('down'); })
    .each(function () { if (this.complete && !this.naturalWidth) { $(this).trigger('error'); } });

  $('#mark').on('submit', function () {
    $(this).find('[name=ids]').val($(this).find(':checkbox:checked').map(function () { return this.value; }).get().join(','));
  });
  $('[data-all]').on('click', function () { $('#mark :checkbox').prop('checked', true); });

  $('[data-copy]').on('click', function () {
    var button = $(this), link = location.origin + button.data('copy'), field = $('<input>').val(link).appendTo('body').select();
    document.execCommand('copy');
    field.remove();
    button.text('Copied');
  });
  $('[data-print]').on('click', function () { window.print(); });

  if ($('#guide-source').length && window.marked) { $('#guide').html(marked($('#guide-source').val())); }
});
