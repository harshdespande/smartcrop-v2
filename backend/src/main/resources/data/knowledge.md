# SmartCrop built-in knowledge. Each entry starts with "## [KIND] Title".
# KIND is one of ABOUT, HOWTO, RULES, PRICES, FAQ, DISCLAIMER. Edit the text, keep the heading format.

## [ABOUT] What is SmartCrop
SmartCrop is a web application that helps a farmer choose a crop for their farm. The farmer enters soil type, season, water, irrigation, district, land area and budget. SmartCrop compares common crops with these details, ranks them with a fixed formula, and shows a score out of 100, a colour rating (green, yellow or red), expected cost, income and profit, the main risks, and the reason behind every score. It is a first-level decision aid for farmers and students. It is not a replacement for the government Soil Health Card or advice from the local agriculture officer.

## [ABOUT] Which crops SmartCrop covers
SmartCrop currently covers 15 crops: Tomato, Onion, Brinjal, Okra (bhindi), Green Chilli, Cabbage, Cauliflower, Cucumber, Bottle Gourd, Spinach, Potato, Soybean, Groundnut, Wheat and Jowar. The admin can add more crops or switch a crop off. Market prices come from mandis in Maharashtra, so the app is designed mainly for Maharashtra farmers.

## [HOWTO] How to create an account and log in
Open SmartCrop and click Register. Enter your full name, email and a password of at least 8 characters, type the password again, and click Create account. You are logged in straight away and taken to the farm form. Next time, click Log in and enter the same email and password. Farmer accounts are free. Click Log out at the top right when you finish, especially on a shared computer.

## [HOWTO] How to fill in the farm form
After logging in, click Check my farm. Choose your soil type (black, red, loamy, sandy loam, clay or sandy), the season you want to sow in (rainy Kharif, winter Rabi or summer Zaid), how much water you have (low, medium or high) and your irrigation (rainfed, well or borewell, canal, or drip). Choose your district so SmartCrop can use your nearest mandi prices; choose "Not sure" if your district is not listed. Village is optional. Enter your land area in acres (0.1 to 1000) and the money you can spend on this crop in rupees (at least 1,000). Then click Show suitable crops. The form remembers your last answers, so you can change one thing and try again.

## [HOWTO] How to choose your soil type
Black soil is dark, sticky when wet and cracks when dry. Red soil is reddish, drains fast and is often less fertile. Loamy soil is soft, crumbly and holds water well. Sandy loam is loamy soil with more sand and drains well. Clay soil is heavy and holds a lot of water. Sandy soil is loose, gritty and dries quickly. If you are not sure, your Soil Health Card or local agriculture officer can tell you. SmartCrop only asks for the soil type, not a lab test.

## [HOWTO] How to read the results page
The results page lists every crop, best first. Crops that fit all your limits come first, sorted by score; crops that break a limit (over budget, wrong season or far too little water) come after them, even if their score is high. Each crop card shows its rank, score out of 100, a colour badge, total cost, expected income, expected profit, a profit range, the price used and where it came from, four risks (water, weather, market, budget) and the number of days from sowing to harvest. Click "Why this score?" to see the six factor bars with their points and reasons. Click Change farm details to go back to the form.

## [HOWTO] What to do when no crop fits
If none of the crops fits all your limits, a red box explains the most common reason. If the reason is "Over budget", the box shows your budget per acre, and each crop card says how many acres your budget can cover. You can try a smaller land area, a bigger budget, another season, or better irrigation. The crops are still ranked by score so you can see the closest options.

## [HOWTO] How to use the chatbot
Click Ask SmartCrop at the top and type a question in simple words, for example "Which soil is ideal for onion?", "What is the price of tomato?" or "Why is a crop marked red?". The chatbot answers only from SmartCrop's own knowledge base: the crop table, the latest mandi prices, the scoring rules, these help pages and the FAQ. Under each answer it shows the sources it used. If the answer is not in its knowledge base, it says "Not found in my knowledge base" instead of guessing. It cannot see your farm details or your past results.

## [HOWTO] What the admin can do
The admin logs in with the admin account and opens the Admin page. Overview shows the number of users, crops in use, and crops whose figures still need a source. Users lists all accounts. Crops lets the admin edit a crop's soils, seasons, temperature range, cost, yield, indicative price, demand, price volatility, weather sensitivity, days to harvest, mandi names, source and year, add a new crop, or switch a crop off. Prices shows each price download and the latest mandi median per crop, with a Fetch prices now button. Knowledge shows the chatbot's knowledge entries and lets the admin add or edit their own entries and rebuild the knowledge base. Chat log lists recent questions and answers.

## [RULES] How the SmartCrop score is calculated
Every crop gets a score from 0 to 100 on six factors. The final score is the weighted sum: Soil 25, Weather 20, Water 15, Market 15, Profit 15, Budget 10, which add up to 100. For example, a crop that scores 100 on soil earns 25 points, and a crop that scores 60 on soil earns 15 points. The formula is fixed and the same for everyone, so the same farm always gets the same result. AI does not choose the ranking.

## [RULES] Soil factor
The soil factor is 100 if your soil is one of the crop's ideal soils, 60 if it is a suitable but not ideal soil, and 20 otherwise. It carries 25 of the 100 points.

## [RULES] Weather factor
The weather factor mixes two parts. Season fit counts for 60 percent: 100 if the crop is normally grown in your chosen season, 20 if not. Temperature fit counts for 40 percent: 100 if the expected temperature is inside the crop's comfortable range, minus 12 for every degree outside it. For now SmartCrop uses a typical temperature for each season: about 27°C for the rainy season, 20°C for winter and 33°C for summer. Live weather will be added later. The weather factor carries 20 points.

## [RULES] Water factor and irrigation
Your water supply is low, medium or high. A rainfed farm outside the rainy season counts as one level lower, because there is no rain to depend on. Drip irrigation counts as one level higher, because it makes the same water go further. If your supply covers the crop's water need, the water factor is 100. If it is one level short, it is 45. If it is two levels short, it is 10, and the crop is blocked for "Not enough water". The water factor carries 15 points.

## [RULES] Market factor
The market factor starts from demand: 100 for high demand, 70 for medium and 40 for low. Then it subtracts a penalty for unstable prices: nothing for low price volatility, 10 for medium and 25 for high. A crop that everyone wants is less attractive if its price can crash at harvest. The market factor carries 15 points.

## [RULES] Profit factor and profit range
Cost is the crop's cost per acre times your land area. Income is the yield per acre times your land area times the price per quintal. Profit is income minus cost. The profit factor uses the profit for each rupee spent: 1 rupee of profit per rupee spent scores about 33, 3 rupees scores about 70, 5 rupees about 86 and 7 rupees about 94; a loss scores 0. The profit range shows what happens if the price at harvest is lower or higher: plus or minus 10 percent for crops with stable prices, 25 percent for somewhat unstable prices and 40 percent for very unstable prices. The profit factor carries 15 points.

## [RULES] Budget factor and over budget
If the total cost fits your budget, the budget factor is 100. If not, it is your budget divided by the cost, times 100. For example, a cost of 1,00,000 rupees on a budget of 50,000 rupees gives 50. A crop that costs more than your budget is also blocked as "Over budget". SmartCrop then shows how many acres your budget can cover for that crop. The budget factor carries 10 points.

## [RULES] Hard limits and why a high score can still be red
Before ranking, every crop is checked against three hard limits: it must fit your budget, it must be grown in your chosen season, and your water must not be two or more levels short of its need. A crop that breaks any limit is marked "Not possible now", gets a red badge and is listed after every crop that passes, even if its score is higher. This stops SmartCrop from recommending a crop you cannot afford, cannot water or cannot grow in that season.

## [RULES] What the colours mean
Green means a score of 70 or more and a good fit. Yellow means a score from 45 to 69: possible, but check the weak points. Red means a score below 45, or a crop that breaks a hard limit. Each factor bar in "Why this score?" uses the same colours for that factor's own score.

## [RULES] The four risks
Water risk is low if your water fully covers the crop's need, medium if it is one level short, and high if it is far short. Weather risk is high if the crop is out of season; otherwise it is the crop's own sensitivity to weather, raised by one level if the temperature is outside its comfortable range. Market risk is the crop's price volatility. Budget risk is low if the cost uses 80 percent of your budget or less, medium if it uses up to 100 percent, and high if it is more than your budget.

## [PRICES] How SmartCrop chooses the price for a crop
SmartCrop downloads the day's mandi prices from data.gov.in (Agmarknet, "Current Daily Price of Various Commodities from Various Markets") every evening at 6:30 pm and keeps the history. For each crop it uses the median modal price on the latest date within the last 30 days. It first looks at mandis in your district, then all Maharashtra mandis, then mandis across India. If none of these has a recent price, it uses the indicative price from the crop table. Each crop card says which one was used, the date and the number of markets. Prices are in rupees per quintal.

## [PRICES] What modal price, median and quintal mean
A quintal is 100 kilograms. Mandi prices are given in rupees per quintal. Each mandi reports a minimum, maximum and modal price for the day; the modal price is the price at which most of the produce was sold. When several mandis report the same crop, SmartCrop takes the median, the middle value, so one very high or very low market does not pull the price too much.

## [FAQ] Does SmartCrop replace the Soil Health Card?
No. The government Soil Health Card is a lab test of 12 soil parameters (N, P, K, S, Zn, Fe, Cu, Mn, B, pH, EC and OC), issued once every three years, with fertiliser advice. SmartCrop only asks for your soil type and does not test your soil. Use SmartCrop as a first step to compare crops, and follow your Soil Health Card and local agriculture officer for fertiliser and final decisions. The Soil Health Card portal is soilhealth.dac.gov.in.

## [FAQ] Why does SmartCrop not ask for N, P and K values?
Most farmers do not have recent lab values, so SmartCrop keeps the form simple and asks only for the soil type. Adding optional Soil Health Card values is planned as future work.

## [FAQ] How accurate is SmartCrop?
SmartCrop does not promise a fixed accuracy such as 99 percent. The formula is checked with unit tests that compare its answers with hand calculations, and the project report measures how often its top crops match a reference for a few districts. Crop costs and yields are indicative and mandi prices change every day, so real results on your farm can differ.

## [FAQ] Where do the crop numbers come from?
The cost per acre, yield, indicative price, temperature range and other crop figures started from the earlier SmartCrop project's data and are marked "indicative; to verify". The admin checks each crop against a trusted source, such as a state agriculture department or agricultural university publication, and fills in the source and year. The admin's Crops page shows "To verify" for crops that are not yet checked.

## [FAQ] What are Kharif, Rabi and Zaid?
Kharif is the rainy season crop, usually sown in June and July with the monsoon. Rabi is the winter crop, usually sown in October and November. Zaid is the short summer crop, usually sown in February and March. In SmartCrop these are called rainy, winter and summer.

## [FAQ] Why does my district show a state or India price?
Not every mandi reports every crop every day. If no mandi in your district reported a crop in the last 30 days, SmartCrop uses the Maharashtra median, and if Maharashtra has none, the India median. For a few crops only one or two markets may report on a day, so the price is less reliable; the crop card shows the number of markets.

## [FAQ] Is my data safe?
SmartCrop stores your name, email and a scrambled (hashed) password; it never stores your password as plain text. Your farm details are used to calculate the results. The chatbot sends only your question and the matching knowledge entries to the AI service, not your name or email.

## [DISCLAIMER] Disclaimer
SmartCrop is a first-level decision aid. Crop costs and yields are indicative and mandi prices change every day. It does not replace your Soil Health Card or advice from your local agriculture officer. Please check with them before you spend money.
