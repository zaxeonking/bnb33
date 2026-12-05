/* Daftar isi otomatis dari judul <h2>. Halaman tetap terbaca penuh tanpa JavaScript. */
(function () {
  var sections = document.querySelectorAll('main section');
  if (sections.length < 4) return;

  var list = document.createElement('ol');
  sections.forEach(function (sec, i) {
    var h2 = sec.querySelector('h2');
    if (!h2) return;
    sec.id = sec.id || 'bagian-' + (i + 1);
    var li = document.createElement('li');
    var a = document.createElement('a');
    a.href = '#' + sec.id;
    a.textContent = h2.textContent.replace(/^\d+\.\s*/, '');   // nomor dibuat oleh <ol>
    li.appendChild(a);
    list.appendChild(li);
  });

  var box = document.createElement('details');
  box.className = 'toc';
  var title = document.createElement('summary');
  title.textContent = 'Daftar isi';
  box.appendChild(title);
  box.appendChild(list);

  var intro = document.querySelector('main > p:not(.muted)');
  if (intro && intro.parentNode) intro.parentNode.insertBefore(box, intro.nextSibling);
})();
