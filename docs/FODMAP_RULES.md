# FodmapBulk — Clinical FODMAP Rules & Lean Bulking

Rules below are evaluated locally by `FodmapRuleEngine` / `FodmapClassifier` and shown as GREEN/AMBER/RED tags across the app: **Coach** answers, **Plan** meals, **Kitchen** shopping and pantry rows, **Database** barcode/OCR results. No cloud service is required; Room v5 stores the reference data and weight history offline.

## 1. Monash University Elimination Protocol (Phase 1)
* **Duration**: 2 to 6 weeks strictly eliminating fermentable short-chain carbohydrates (Oligosaccharides, Disaccharides, Monosaccharides, Polyols).
* **Goal**: Symptom resolution while sustaining a caloric surplus (~2,900 kcal) for athletic hypertrophy.

---

## 2. Trigger Word Dictionaries (French & English)

### Strict Red Alert Triggers (Must Avoid in Phase 1)
| Trigger (FR / EN) | Subgroup | Mechanism of Symptom Generation |
| :--- | :--- | :--- |
| `ail` / `garlic` | Fructan (Oligosaccharide) | High fructan density; rapidly fermented in colon causing gas/distention |
| `oignon` / `onion` | Fructan (Oligosaccharide) | Fructan polymer poorly absorbed in human small intestine |
| `inuline` / `inulin` | Fructan (Prebiotic fiber) | Industrial additive causing severe cramping and osmotic diarrhea |
| `chicorée` / `chicory root` | Fructan | High-fructan root extract often added to protein bars and yogurts |
| `sirop de glucose-fructose` / `HFCS`| Free Fructose | Excess fructose exceeding glucose transport capacity (GLUT-5 saturation) |
| `miel` / `honey` | Excess Fructose | Natural high-fructose sweetener |
| `sorbitol` / `E420` | Polyol | Sugar alcohol poorly absorbed; induces osmotic fluid shifts |
| `mannitol` / `E421` | Polyol | Sugar alcohol causing osmotic bloating |
| `xylitol` / `E967` | Polyol | Polyol commonly found in sugar-free protein supplements |
| `maltitol` / `E965` | Polyol | High-laxative threshold polyol |
| `isomalt` / `E953` | Polyol | Hydrogenated disaccharide polyol |
| `lactose` | Disaccharide | Lactase enzyme deficiency leading to lactose fermentation |
| `echalote` / `shallot` | Fructan | Concentrated allium fructan source |

### Amber / Caution Triggers (Portion-Dependent)
| Trigger (FR / EN) | Subgroup | Safe Portion Boundary | Notes |
| :--- | :--- | :--- | :--- |
| `blé` / `wheat` | Fructan | 25g - 40g dry | Safe in small amounts (e.g., Croquants anis ~25g, Ebly ~45g dry) |
| `seigle` / `rye` | Fructan | Avoid or < 20g | Rye bread is high in fructans |
| `orge` / `barley` | Fructan | < 30g | Limit pearl barley |
| `pois chiche` / `chickpea` | GOS / Fructan | 42g (canned & rinsed) | Canned chickpeas leach oligosaccharides into brine |
| `lentille` / `lentil` | GOS | 46g (canned & rinsed) | Limit portions; do not consume dried lentils boiled unrinsed |

---

## 3. High-Calorie Bulking Staples (~2,900 kcal)

During Phase 1, gut symptoms can easily derail caloric surplus goals. The following foods have zero or minimal FODMAPs and form the backbone of lean bulking:

1. **Clean Proteins**:
   - Chicken breast, turkey tenderloin, lean beef, ground kefta (without onion/garlic).
   - Whole eggs (0g FODMAPs, high leucine content).
   - Canned tuna in olive oil or brine, sardines, wild salmon.
2. **Dense Low-FODMAP Carbohydrates**:
   - White Basmati & Jasmine rice (unlimited safe portion).
   - Boiled potatoes & sweet potatoes (potatoes: 0 FODMAPs; sweet potatoes: up to 75g).
   - Rolled oats (safe up to 50g-60g dry per meal).
   - Gluten-free rice cakes and cornflakes.
3. **Calorie-Dense Healthy Fats**:
   - Extra virgin olive oil (*Zit Zitoun*): 0g FODMAPs, ideal for boosting caloric intake (120 kcal per 15ml tablespoon).
   - 100% pure natural peanut butter (safe up to 50g / 2 tablespoons per meal).
   - Hard aged cheeses (Parmesan, Cheddar, Gouda, Edam): Lactose is naturally digested during fermentation (< 0.1g lactose per serving).

---

## 4. The Moroccan Culinary Strategy & Chermoula Adaptations
* **Garlic-Infused Oil**: Fructans in garlic and onions are **water-soluble** but completely **insoluble in lipids**. Sautéing garlic cloves in warm olive oil and removing the cloves extracts fat-soluble aromatic sulfides into the oil with **zero fructans**.
* **Green Spring Onion Tops**: The green stalk of scallions contains 0 fructans and delivers authentic Moroccan onion flavor safely.
* **Cumin, Paprika, Coriander & Ginger**: All dried spices and fresh herbs (parsley, cilantro) are low-FODMAP and safe for digestive recovery.

---

## 5. FODMAP Stacking Formula
FODMAP stacking occurs when multiple moderate-FODMAP foods sharing the same subgroup are ingested in the same meal or within a 3 to 4 hour window:

$$\text{Stacking Load} = \sum_{i=1}^{n} \frac{\text{Grams}_i}{\text{GreenLimit}_i}$$

* $\text{Stacking Load} \le 1.0$: Safe digestion window.
* $\text{Stacking Load} > 1.0$: Risk of abdominal distention, cramping, or altered transit time.
