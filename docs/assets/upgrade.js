(() => {
  const form = document.getElementById('upgrade');
  const fields = Array.from(form.querySelectorAll('input'));
  const price = form.querySelector('.forge-price');
  const breakdown = form.querySelector('#breakdown');

  function cost(rate, normal, extra, multiplier) {
    const [whole, fraction = ''] = String(multiplier).split('.');
    const scale = 10n ** BigInt(fraction.length);
    const premium = (BigInt(rate) * BigInt(whole + fraction) + scale - 1n) / scale;
    return rate * normal + Number(premium) * extra;
  }

  function update() {
    price.hidden = true;
    const invalid = fields.find(field => !field.validity.valid);
    if (invalid) {
      const unit = invalid.step === 'any' ? 'a number' : 'a whole number';
      breakdown.textContent = invalid.labels[0].textContent + ' must be ' + unit + ' from ' + invalid.min + ' to ' + invalid.max + '.';
      return;
    }
    const values = Object.fromEntries(fields.map(field => [field.name, field.valueAsNumber]));
    const {current, target, limit, extra, multiplier, modded, cap, apothic} = values;
    const fallback = limit + (modded < 0 ? extra : modded);
    const ceiling = Number.isNaN(apothic) ? 255 : apothic;
    const maximum = Math.min(ceiling, limit + extra, Number.isNaN(cap) ? fallback : Math.max(limit, cap));
    if (ceiling === 0) {
      breakdown.textContent = 'Apothic Enchanting disables this enchantment. No levels can be purchased.';
      return;
    }
    if (target <= current) {
      breakdown.textContent = 'Choose a target above the current level.';
      return;
    }
    if (target > maximum) {
      breakdown.textContent = 'This setup allows upgrades up to level ' + maximum + '. Check the global allowance and the limit for this enchantment.';
      return;
    }
    const above = Math.max(0, target - Math.max(current, limit));
    const normal = target - current - above;
    const xp = cost(values.xp, normal, above, multiplier);
    const diamonds = cost(values.diamonds, normal, above, multiplier);
    price.querySelector('.xp').textContent = xp.toLocaleString('en-US') + (xp === 1 ? ' XP point' : ' XP points');
    price.querySelector('.diamond').textContent = diamonds.toLocaleString('en-US') + (diamonds === 1 ? ' diamond' : ' diamonds');
    price.hidden = false;
    breakdown.textContent = normal + ' normal level' + (normal === 1 ? '' : 's') +
      ' + ' + above + ' extra level' + (above === 1 ? '' : 's');
  }

  form.addEventListener('input', update);
  form.addEventListener('submit', event => event.preventDefault());
  form.addEventListener('reset', event => {
    event.preventDefault();
    for (const field of fields) field.value = field.defaultValue;
    form.querySelector('details').open = false;
    update();
  });
  form.querySelector('#try-extra').addEventListener('click', () => {
    const example = {current: 3, target: 7, limit: 5, xp: 37, diamonds: 3, extra: 2, multiplier: 1.5, modded: -1, cap: 7, apothic: ''};
    for (const field of fields) field.value = example[field.name];
    form.querySelector('details').open = true;
    update();
  });
  form.hidden = false;
  update();
})();
