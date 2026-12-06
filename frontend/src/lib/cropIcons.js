const ICONS = {
  tomato: '🍅',
  onion: '🧅',
  brinjal: '🍆',
  okra: '🫛',
  'green chilli': '🌶️',
  cabbage: '🥬',
  cauliflower: '🥦',
  cucumber: '🥒',
  'bottle gourd': '🥒',
  spinach: '🍃',
  potato: '🥔',
  soybean: '🫘',
  groundnut: '🥜',
  wheat: '🌾',
  jowar: '🌾',
}

export function cropIcon(name) {
  return ICONS[(name ?? '').toLowerCase()] ?? '🌱'
}
