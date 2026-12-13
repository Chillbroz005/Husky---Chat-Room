const shortFirst = 'air ash bay dew dry fly ice ivy low mud new oak red sea sky sun tan wet'.split(' ');
const shortSecond = 'ant ape bat bee cat cod cow cub dog doe eel elk emu fin fox hen jay kit koi owl pug ram ray roe yak'.split(' ');
const longFirst = 'aqua blue calm cool cyan dawn dusk fern gold gray jade lake leaf lime mild mint moss noon pine pink plum reed rose sage sand silk snow star teal warm wave wild wind'.split(' ');
const longSecond = 'bass bear boar colt crab crow dove duck fawn frog gull hare hawk ibex kite kiwi lamb lark lion lynx mink mole moth newt orca pike pony seal shad slug swan teal toad tuna vole wolf wren'.split(' ');
const pair = (first, second) => first.flatMap(prefix => second.map(suffix => `${prefix}_${suffix}`));
const pools = [
  pair(shortFirst, shortSecond),
  pair(longFirst, shortSecond),
  pair(longFirst, longSecond)
];

function randomIndex(length) {
  const sample = crypto.getRandomValues(new Uint32Array(1))[0];
  return Math.floor(sample * length / 0x100000000);
}

export function pickRoomName(taken = new Set()) {
  for (const pool of pools) {
    const available = taken.size ? pool.filter(name => !taken.has(name)) : pool;
    if (available.length) return available[randomIndex(available.length)];
  }
  // Keep joins available even in rooms where all three pools have been reserved.
  let name;
  do {
    const base = pools[2][randomIndex(pools[2].length)];
    const suffix = crypto.getRandomValues(new Uint32Array(1))[0].toString(36);
    name = `${base}_${suffix}`;
  } while (taken.has(name));
  return name;
}
