export const SOILS = [
  { value: 'black', label: 'Black', hint: 'Dark, sticky when wet, cracks when dry' },
  { value: 'red', label: 'Red', hint: 'Reddish, drains fast, often less fertile' },
  { value: 'loamy', label: 'Loamy', hint: 'Soft, crumbly, holds water well' },
  { value: 'sandy_loam', label: 'Sandy loam', hint: 'Loamy with more sand, drains well' },
  { value: 'clay', label: 'Clay', hint: 'Heavy, holds a lot of water' },
  { value: 'sandy', label: 'Sandy', hint: 'Loose, gritty, dries quickly' },
]

export const SEASONS = [
  { value: 'rainy', label: 'Rainy (Kharif)', hint: 'Sown June to July' },
  { value: 'winter', label: 'Winter (Rabi)', hint: 'Sown October to November' },
  { value: 'summer', label: 'Summer (Zaid)', hint: 'Sown February to March' },
]

export const WATER = [
  { value: 'low', label: 'Low', hint: 'Water is often short' },
  { value: 'medium', label: 'Medium', hint: 'Enough for most of the season' },
  { value: 'high', label: 'High', hint: 'Plenty of water all season' },
]

export const IRRIGATION = [
  { value: 'rainfed', label: 'Rainfed', hint: 'Only rain, no irrigation' },
  { value: 'well', label: 'Well / borewell', hint: 'Water pumped from a well' },
  { value: 'canal', label: 'Canal', hint: 'Water from a canal' },
  { value: 'drip', label: 'Drip', hint: 'Drip lines, saves water' },
]

export const DISTRICTS = [
  'Ahilyanagar', 'Akola', 'Amarawati', 'Beed', 'Bhandara', 'Buldhana', 'Chandrapur', 'Chattrapati Sambhajinagar',
  'Dharashiv', 'Dhule', 'Gadchiroli', 'Gondiya', 'Hingoli', 'Jalgaon', 'Jalna', 'Kolhapur', 'Latur', 'Mumbai',
  'Nagpur', 'Nanded', 'Nandurbar', 'Nashik', 'Palghar', 'Parbhani', 'Pune', 'Raigad', 'Ratnagiri', 'Sangli',
  'Satara', 'Solapur', 'Thane', 'Wardha', 'Washim', 'Yavatmal',
]

export const WEIGHTS = [
  { key: 'soil', label: 'Soil', weight: 25, text: 'Does the crop suit your soil type?' },
  { key: 'weather', label: 'Weather', weight: 20, text: 'Is it the right season and temperature?' },
  { key: 'water', label: 'Water', weight: 15, text: 'Is your water enough for the crop?' },
  { key: 'market', label: 'Market', weight: 15, text: 'Is demand good and is the price stable?' },
  { key: 'profit', label: 'Profit', weight: 15, text: 'How much profit for each rupee spent?' },
  { key: 'budget', label: 'Budget', weight: 10, text: 'Does the cost fit your budget?' },
]

export function labelOf(list, value) {
  return list.find((o) => o.value === value)?.label ?? value
}
