# FODMAP Rules & Lean Bulking

## Unpackaged Whole Foods
Whole foods use Monash-style gram thresholds stored as `greenMaxGrams` and `amberMaxGrams`. `PortionCalculator` converts weight into calories, macros, a traffic-light badge, and a `stackingLoad` factor:
- **Green**: Portion is within safe Monash low-FODMAP boundaries.
- **Amber**: Portion-dependent; contains moderate FODMAPs.
- **Red**: Portion exceeds safe limits.

## Moroccan & Packaged Foods Rules
- **Croquants anis (Fekkas anis)**: Contains wheat flour and aniseed. Aniseed contains fructans at higher doses. Safe serving is limited to **25g-30g**.
- **Café VIP grains**: Pure coffee beans are naturally FODMAP-free (**Green**).
- **Ebly (blé dur précuit)**: Durum wheat contains fructans. Safe portion limit is **40g-45g dry / ~100g cooked** (**Amber**). For higher carb meals, pair with white rice or potatoes.
- **Moroccan Tagines & Chermoula**: Garlic and onion fructans are water-soluble but **insoluble in oil**. Sautéing garlic in olive oil and discarding the cloves produces safe, authentic flavor with 0 FODMAPs. Use green spring onion tops for onion notes.

## Stacking Load Factor
FODMAP stacking occurs when multiple moderate-FODMAP foods from the same category are eaten within a 3-4 hour window.
`stackingLoad = grams / greenMaxGrams`.
When the sum of stacking loads in a meal exceeds 1.0, symptoms can emerge. FodmapBulk's Day Planner tracks cumulative stacking to protect your digestive system during high-calorie lean bulking.
