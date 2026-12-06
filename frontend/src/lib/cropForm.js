export const LEVELS = ['low', 'medium', 'high']

export const EMPTY_CROP = {
  name: '',
  marathiName: '',
  idealSoils: [],
  okSoils: [],
  seasons: [],
  tempMin: '',
  tempMax: '',
  waterNeed: 'medium',
  costPerAcre: '',
  yieldQPerAcre: '',
  pricePerQ: '',
  demand: 'medium',
  priceVolatility: 'medium',
  weatherSensitivity: 'medium',
  durationDays: '',
  source: '',
  sourceYear: '',
  marketNames: '',
  active: true,
}

export function splitList(value) {
  return value ? value.split('|').filter(Boolean) : []
}

export function cropToForm(crop) {
  return {
    ...EMPTY_CROP,
    ...crop,
    marathiName: crop.marathiName ?? '',
    idealSoils: splitList(crop.idealSoils),
    okSoils: splitList(crop.okSoils),
    seasons: splitList(crop.seasons),
    source: crop.source ?? '',
    sourceYear: crop.sourceYear ?? '',
    marketNames: splitList(crop.marketNames).join(', '),
  }
}

export function formToRequest(form) {
  return {
    name: form.name.trim(),
    marathiName: form.marathiName,
    idealSoils: form.idealSoils,
    okSoils: form.okSoils,
    seasons: form.seasons,
    tempMin: Number(form.tempMin),
    tempMax: Number(form.tempMax),
    waterNeed: form.waterNeed,
    costPerAcre: Number(form.costPerAcre),
    yieldQPerAcre: Number(form.yieldQPerAcre),
    pricePerQ: Number(form.pricePerQ),
    demand: form.demand,
    priceVolatility: form.priceVolatility,
    weatherSensitivity: form.weatherSensitivity,
    durationDays: Number(form.durationDays),
    source: form.source,
    sourceYear: form.sourceYear,
    marketNames: form.marketNames,
    active: form.active,
  }
}

export function needsSource(crop) {
  const missing = (v) => !v || v.toLowerCase().includes('verify')
  return missing(crop.source) || missing(crop.sourceYear)
}
