"""Generates lang/en_us.json and all recipes. Run: python3 tools/data/gen_data.py"""
import json
import os

REPO = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ASSETS = os.path.join(REPO, 'src/main/resources/assets/tamacraft')
DATA = os.path.join(REPO, 'src/main/resources/data/tamacraft')

PETS = {
    'desert_dragon': ('Desert Dragon', 'Ember Roast', 'Hand it raw food or raw ore and it roasts or smelts it with a little puff of flame.'),
    'jungle_dragon': ('Jungle Dragon', 'Green Thumb', 'Makes the crops and saplings around it grow.'),
    'tide_dragon': ('Tide Dragon', 'Tide Blessing', "While you swim near it you get Water Breathing and Dolphin's Grace."),
    'frost_penguin': ('Frost Penguin', 'Frost Steps', 'While it follows you, water freezes under your feet. Belly-slides on snow and ice.'),
    'ember_pup': ('Ember Pup', 'Warm Heart', 'When you catch fire it gives you Fire Resistance. Swims through lava.'),
    'sculk_wisp': ('Sculk Wisp', 'Echo Sense', 'Sends out a sonar ping that makes hostile mobs nearby glow through walls.'),
    'void_kitten': ('Void Kitten', 'Item Magnet', 'While you are near, it pulls dropped items around it into its backpack, or teleports them to you.'),
    'pebble_golem': ('Pebble Golem', 'Ore Sniffer', 'Sniffs out the best ore nearby (ores from other mods too), points a sparkle trail at it and makes it glow through the walls.'),
    'hex_toad': ('Hex Toad', 'Brew Buddy', 'When it is happy it brews you a random helpful potion effect now and then.'),
    'mimic': ('Mimic', 'Treasure Belly', 'Has 27 slots of belly storage (54 with a backpack) and coughs up little treasures.'),
}

ITEMS = {
    'tamacraft_heart': ('Tamacraft Heart', 'Use it on a wild pet to tame it.'),
    'tama_pager': ('Tama Pager', 'Right-click your pet: stay / follow. Use it in the air: screen of your nearest pet. Beeps when a pet needs care.'),
    'tamacon': ('Tamacon', 'Your guide to pets, care, toys and furniture. Right-click to read.'),
    'pet_brush': ('Pet Brush', 'Brush your pet to keep it clean and happy.'),
    'laser_pointer': ('Laser Pointer', 'Hold right-click: your pets chase the red dot!'),
    'squeaky_ball': ('Squeaky Ball', 'Throw it and your pet brings it back.'),
    'feather_wand': ('Feather Wand', 'Wave it near your pets to play with them.'),
    'pet_kibble': ('Pet Kibble', 'Every pet likes it. Also fills a food bowl.'),
    'fish_crackers': ('Fish Crackers', None),
    'dragon_fruit': ('Dragon Fruit', None),
    'ember_jerky': ('Ember Jerky', None),
    'rock_candy': ('Rock Candy', None),
    'glow_gummy': ('Glow Gummy', None),
    'golden_biscuit': ('Golden Biscuit', None),
    'tama_egg': ('Tama Egg', 'Fainted. Use it on a block to wake your pet up.'),
}

BLOCKS = {
    'pet_bed': 'Pet Bed', 'pet_basket': 'Pet Basket', 'dragon_nest': 'Dragon Nest', 'food_bowl': 'Food Bowl',
    'pet_bath': 'Pet Bath', 'bouncy_mushroom': 'Bouncy Mushroom', 'running_wheel': 'Running Wheel',
    'scratching_post': 'Scratching Post', 'pet_house': 'Pet House',
    'egg_lamp': 'Egg Lamp', 'pet_portrait': 'Pet Portrait', 'toy_box': 'Toy Box', 'pet_flap': 'Pet Flap',
    'treat_dispenser': 'Treat Dispenser', 'pet_incubator': 'Pet Incubator',
}
for _pid, (_name, _t, _d) in PETS.items():
    BLOCKS[f'{_pid}_plush'] = f'{_name} Plush'

lang = {'itemGroup.tamacraft': 'Tamacraft'}
for pid, (name, talent, desc) in PETS.items():
    lang[f'entity.tamacraft.{pid}'] = name
    lang[f'item.tamacraft.{pid}_spawn_egg'] = f'{name} Spawn Egg'
    lang[f'talent.tamacraft.{pid}'] = talent
    lang[f'talent.tamacraft.{pid}.desc'] = desc
for iid, (name, tip) in ITEMS.items():
    lang[f'item.tamacraft.{iid}'] = name
    if tip:
        lang[f'item.tamacraft.{iid}.tooltip'] = tip
lang['item.tamacraft.tama_egg.named'] = "%s's Egg"
for bid, name in BLOCKS.items():
    lang[f'block.tamacraft.{bid}'] = name
BLOCK_TIPS = {
    'pet_bed': 'Pets sleep in it at night or when they are tired. Takes any dye.',
    'pet_basket': 'Pets sleep in it at night or when they are tired. The cushion takes any dye.',
    'dragon_nest': 'Pets (dragons most of all) sleep in it at night or when they are tired.',
    'food_bowl': 'Right-click it with pet food: hungry pets eat from it by themselves.',
    'pet_bath': 'Fill it with a water bucket: dirty pets hop in and come out clean.',
    'bouncy_mushroom': 'Bored pets bounce on it. So can you!',
    'running_wheel': 'Bored pets run in it. Gives a redstone signal while it spins.',
    'scratching_post': 'Bored pets scratch it for fun.',
    'pet_house': 'Pets shelter in it from rain and thunder.',
    'egg_lamp': 'A glowing night light. Click: on / off. Takes any dye.',
    'pet_portrait': 'Hang it up and click it: it paints your nearest pet. Takes any dye.',
    'toy_box': 'Put toys in: bored pets open it and play with them.',
    'pet_flap': 'For a hole in a wall: your pets walk through, everyone else is blocked.',
    'treat_dispenser': 'Fill it with treats, give it a redstone pulse: it shoots one to the hungriest pet.',
    'pet_incubator': 'Put a Tama Egg in: the pet hatches in thirty seconds, fully healed.',
}
for bid in BLOCKS:
    lang[f'block.tamacraft.{bid}.tooltip'] = BLOCK_TIPS.get(bid, 'Click it to squeeze it. A pet sleeping next to a plush of its own kind rests faster.')
# names of the diet item tags (below), shown by recipe viewers
for diet, name in {'meat': 'Meat', 'fish': 'Fish', 'plant': 'Plants', 'sweet': 'Sweets', 'mineral': 'Minerals'}.items():
    lang[f'tag.item.tamacraft.diet.{diet}'] = f'Pet Food: {name}'

lang.update({
    'tooltip.tamacraft.favorite_of': 'Favorite treat of: %s',
    'message.tamacraft.stay': '%s will stay here.',
    'message.tamacraft.follow': '%s follows you again.',
    'message.tamacraft.snack_stored': '%s packed the golden apple into its backpack (%s). It brings you one when you are hurt!',
    'message.tamacraft.snack_no_backpack': '%s needs a backpack to carry golden apples for you. Sneak + right-click it with a chest!',
    'message.tamacraft.snack_full': "%s's backpack is full!",
    'message.tamacraft.full': '%s is full!',
    'message.tamacraft.favorite': '%s loves this treat! ♥',
    'message.tamacraft.tamed': '♥ %s trusts you now!',
    'message.tamacraft.tamed_help': 'Right-click: pet it • Sneak + right-click: pet screen and backpack • Sneak + right-click with a chest: backpack on, with shears: off • Tama Pager on it: stay / follow • Golden apples in its backpack: it feeds you when you are hurt • Craft a Tamacon to learn everything!',
    'message.tamacraft.got_pager': 'You got a Tama Pager! It beeps when your pet needs you.',
    'message.tamacraft.need.hunger': '%s is hungry!',
    'message.tamacraft.need.fun': '%s is bored!',
    'message.tamacraft.need.energy': '%s is sleepy!',
    'message.tamacraft.need.hygiene': '%s needs a bath!',
    'message.tamacraft.need.hurt': '%s is hurt!',
    'message.tamacraft.fainted': '%s fainted and curled up into its egg at %s %s %s. Use the egg to wake it up!',
    'message.tamacraft.fainted_void': '%s fell out of the world and fainted. Its egg is in your inventory: use it to wake it up!',
    'message.tamacraft.no_pet': 'No pet of yours nearby.',
    'message.tamacraft.fed_you': '%s gave you a golden apple! (%s left)',
    'message.tamacraft.too_sad': '%s is too sad to help right now...',
    'message.tamacraft.talent.warm': '%s keeps you safe from the flames!',
    'message.tamacraft.talent.ore': '%s sniffed out %s!',
    'message.tamacraft.talent.brew': '%s brewed you %s!',
    'message.tamacraft.talent.treasure': '%s coughed up a treasure!',
    'message.tamacraft.incubating': '%s is warming up in the incubator...',
    'message.tamacraft.portrait': 'You painted a portrait of %s!',
    'message.tamacraft.portrait_none': 'None of your pets is close enough to paint.',
    'gui.tamacraft.sit': 'Sit',
    'gui.tamacraft.tamacon.contents': 'Contents',
    'gui.tamacraft.follow': 'Follow',
    'gui.tamacraft.wander': 'Wander',
    'gui.tamacraft.backpack': 'Backpack',
    'gui.tamacraft.no_backpack_title': 'Backpack',
    'gui.tamacraft.no_backpack': 'No backpack yet! Sneak + right-click your pet with a chest to give it one.',
    'gui.tamacraft.talent': 'Talent',
    'gui.tamacraft.mood.miserable': 'Miserable',
    'gui.tamacraft.mood.sad': 'Sad',
    'gui.tamacraft.mood.okay': 'Okay',
    'gui.tamacraft.mood.happy': 'Happy',
    'gui.tamacraft.mood.ecstatic': 'Ecstatic!',
    'gui.tamacraft.need.hunger': 'Hunger: %s / 100',
    'gui.tamacraft.need.fun': 'Fun: %s / 100',
    'gui.tamacraft.need.energy': 'Energy: %s / 100',
    'gui.tamacraft.need.hygiene': 'Hygiene: %s / 100',
})
# ------------------------------------------------------------------ Tamacon (in-game guide)
FOUND = {
    'desert_dragon': 'desert pyramids (40%)', 'jungle_dragon': 'jungle temples (40%)', 'tide_dragon': 'ocean monuments (50%)',
    'frost_penguin': 'igloos (45%)', 'ember_pup': 'nether fortresses (30%)', 'sculk_wisp': 'ancient cities (50%)',
    'void_kitten': 'end cities (30%)', 'pebble_golem': 'trail ruins (35%) and mineshafts (8%)', 'hex_toad': 'swamp huts (45%)',
    'mimic': 'trial chambers (30%) and woodland mansions (60%)',
}
TREAT = {
    'desert_dragon': 'Dragon Fruit', 'jungle_dragon': 'Dragon Fruit', 'tide_dragon': 'Fish Crackers', 'frost_penguin': 'Fish Crackers',
    'ember_pup': 'Ember Jerky', 'sculk_wisp': 'Glow Gummy', 'void_kitten': 'Fish Crackers', 'pebble_golem': 'Rock Candy',
    'hex_toad': 'Glow Gummy', 'mimic': 'Golden Biscuit',
}
FIGHT = {
    'desert_dragon': 'a puff of fire that sets enemies alight', 'jungle_dragon': 'a poison bite', 'tide_dragon': 'a bubble blast that knocks enemies back',
    'frost_penguin': 'a volley of snowballs that slows enemies', 'ember_pup': 'a burning bite', 'sculk_wisp': 'a sonic chirp',
    'void_kitten': 'a blink strike: it teleports next to the enemy', 'pebble_golem': 'a heavy ground slam', 'hex_toad': 'a hex tongue that weakens',
    'mimic': 'a big chomp',
}
EXTRA = {
    'desert_dragon': 'It is a dragon, so it flies after you when that is faster, and sometimes just for fun. Sand and sun make it happy.',
    'jungle_dragon': 'It flies after you when that is faster, and sometimes just for fun. Leaf wings, a hibiscus flower and a very green thumb.',
    'tide_dragon': 'It swims as well as it flies and never needs air under water. Bring it along when you dive!',
    'frost_penguin': 'On snow and ice it belly-slides. It never gets cold, but it loves a warm campfire anyway.',
    'ember_pup': 'Fire and lava cannot hurt it, and it swims through lava like other pets swim through water.',
    'sculk_wisp': 'It floats instead of walking and is so quiet that sculk sensors never notice it.',
    'void_kitten': 'If it gets lost it simply teleports back to you.',
    'pebble_golem': 'Slow but very tough. The ore it sniffs out glows through the walls for twenty seconds.',
    'hex_toad': 'It hops everywhere and loves rain and swamps.',
    'mimic': 'A living chest! Its belly already holds 27 items without a backpack, 54 with one.',
}
TAMACON = {
    'welcome': ('Welcome!', 'The Tamacon knows everything about the ten rare pets of this world and how to make them happy.\n\n'
                'Use the arrows, your mouse wheel or the arrow keys to turn the pages, and click a chapter on the contents page to jump there.\n\n'
                'Tip: craft a Tamacraft Heart first (red dye and an amethyst shard). You need it to tame a pet.'),
    'finding': ('Finding pets', 'Pets live in structures, but not in every one: each structure rolls once whether a pet lives there.\n\n'
                'Desert pyramid: Desert Dragon. Jungle temple: Jungle Dragon. Ocean monument: Tide Dragon. Igloo: Frost Penguin. '
                'Nether fortress: Ember Pup. Ancient city: Sculk Wisp. End city: Void Kitten. Trail ruins and mineshafts: Pebble Golem. '
                'Swamp hut: Hex Toad. Trial chambers and woodland mansions: Mimic.\n\n'
                'In modpacks, pets also live in look-alike structures from other mods, like the pyramids, witch huts, '
                'mineshafts and mansions of Repurposed Structures.\n\n'
                'Wild pets stay near their home and never despawn. Look inside and around the building. The cute ones run away when hit, '
                'the Ember Pup, Sculk Wisp and Mimic bite back.\n\n'
                'Hold a Tamacraft Heart and wild pets come closer. Right-click one with the heart to tame it.'),
    'controls': ('Controls', 'Right-click with an empty hand: pet it.\n\n'
                 'Sneak + right-click with an empty hand: open the pet screen with its needs, mood, backpack and the Sit / Follow / Wander buttons.\n\n'
                 'Sneak + right-click with a chest: put a backpack on.\n\n'
                 'Sneak + right-click with shears: take the backpack off. Careful: everything inside spills out!\n\n'
                 'Right-click with the Tama Pager: Sit / Stay or Follow.\n\n'
                 'Right-click with food or its favorite treat: feed it. With a golden apple: it goes into its backpack. '
                 'With the Pet Brush: groom it. Leads and name tags work like on any pet.'),
    'care': ('Taking care', 'Every pet has four needs from 0 to 100: Hunger, Fun, Energy and Hygiene. Together they make its mood: '
             'Ecstatic, Happy, Okay, Sad or Miserable.\n\n'
             'Hunger: food, its favorite treat or a Food Bowl.\n'
             'Fun: petting, toys, other pets, the Bouncy Mushroom, the Running Wheel, the Scratching Post, the Toy Box and plushies.\n'
             'Energy: sleeping in a Pet Bed, Basket or Dragon Nest, or sitting.\n'
             'Hygiene: the Pet Brush or a filled Pet Bath.\n\n'
             'Happy pets use their talent, sad ones do not, and miserable pets refuse to fight. '
             'Bond (the hearts on the screen) grows with every bit of care and makes talents recharge faster.\n\n'
             'Needs only change while the pet is loaded, so a pet left at home waits for you.'),
    'pager': ('Tama Pager', 'You get a free Tama Pager when you tame your first pet, and you can craft more.\n\n'
              'Right-click your pet with it to tell it to stay or to follow you. Use it in the air to open the screen of your nearest pet '
              '(up to 64 blocks away).\n\n'
              'While it is in your inventory it beeps when a pet is hungry, bored, sleepy, dirty or hurt.'),
    'backpack': ('Backpack', 'Sneak + right-click your pet with a chest and it wears a backpack with 27 slots. '
                 'Open it with sneak + right-click (empty hand) and put anything in.\n\n'
                 'Golden apples in the backpack are special: when your health gets low, your pet runs to you and feeds you one. '
                 'Right-click your pet with a golden apple to pack it straight into the backpack.\n\n'
                 'Food in the backpack is the pet\'s own lunch box: when it gets hurt in a fight, it eats from it.\n\n'
                 'Sneak + right-click with shears takes the backpack off and everything spills out.'),
    'combat': ('Fighting', 'Your pet fights with you like a wolf: it attacks whatever attacks you and whatever you attack, each pet in its own style.\n\n'
               'Below a third of its health it stops fighting, runs to you and eats food from its backpack to heal.\n\n'
               'A tamed pet never dies. It faints and curls up into a Tama Egg that keeps its name, needs, bond and backpack. '
               'Use the egg on a block to wake it up again.'),
    'flying': ('Flying dragons', 'The Desert, Jungle and Tide Dragon have wings and use them. When you are far away or up on a ledge, '
               'a dragon simply flies after you, and now and then it takes off just for the joy of it.\n\n'
               'Dragons never take fall damage. Tell one to stay with the Tama Pager and it stays on the ground.'),
    'food': ('Food', 'Pet Kibble: every pet likes it. It also fills a Food Bowl.\n\n'
             'Favorite treats feed more, heal more and give bond: Dragon Fruit (dragons), Fish Crackers (Tide Dragon, Frost Penguin, Void Kitten), '
             'Ember Jerky (Ember Pup), Rock Candy (Pebble Golem), Glow Gummy (Sculk Wisp, Hex Toad) and the Golden Biscuit (Mimic).\n\n'
             'Pets also eat their usual food: meat, fish, fruit or vegetables depending on the pet. Everything is craftable.'),
    'toys': ('Toys', 'Laser Pointer: hold right-click and your pets chase the red dot and pounce on it.\n\n'
             'Squeaky Ball: throw it and your pet fetches it back to you.\n\n'
             'Feather Wand: wave it near your pets and they jump and swipe at it.\n\n'
             'Pet Brush: grooming fills Hygiene. Pets also play with each other when they meet.'),
    'furniture': ('Furniture', 'Pets use furniture by themselves when they need it.\n\n'
                  'Pet Bed, Pet Basket, Dragon Nest: they sleep in them at night or when tired.\n'
                  'Food Bowl: right-click it with food, hungry pets eat from it.\n'
                  'Pet Bath: fill it with a water bucket, dirty pets splash around in it.\n'
                  'Bouncy Mushroom: pets (and players) bounce on it.\n'
                  'Running Wheel: a pet runs inside it, and it gives a redstone signal while it spins.\n'
                  'Scratching Post: fun for claws.\n'
                  'Pet House: a shelter from rain and thunder.'),
    'gadgets': ('Pet gadgets', 'Treat Dispenser: fill it with treats or pet food and give it a redstone pulse (a button, a clock, '
                'a daylight sensor). It shoots one treat in an arc to the hungriest pet nearby, and the pet jumps and catches it.\n\n'
                'Pet Incubator: put a Tama Egg in. It glows warm for thirty seconds, the egg wobbles, and your pet hatches fully healed and rested. '
                'Click it with an empty hand to take the egg out early.\n\n'
                'Toy Box: a chest for toys. Bored pets open it by themselves and play with what is inside (real pet toys are the most fun).\n\n'
                'Pet Flap: put it in a one-block hole in a wall. Your pets walk right through, everyone else bumps into it.'),
    'decor': ('Decoration', 'Plushies: there is a plush of every pet. Click one to squeeze it. Lonely pets come and cuddle plushies, '
              'and a pet that sleeps next to a plush of its own kind rests half again as fast.\n\n'
              'Pet Portrait: hang it on a wall and click it with an empty hand: it paints your nearest pet with its name. Click again '
              'to paint the next pet.\n\n'
              'Egg Lamp: a glowing night light, click it to switch it on and off.\n\n'
              'Dye: click the Pet Bed, Pet Basket, Egg Lamp or the portrait backdrop with any dye to change its colour. '
              'Broken furniture keeps its colour.'),
    'reactions': ('Little moments', 'Pets react to the world around them: they dance to a playing jukebox, hop to note blocks, look up at bells, '
                  'warm up at a campfire at night, sniff flowers, beg for cake and for the food you eat, hide from thunder and explosions, '
                  'shake off water, cheer when you level up, curl up next to your bed when you sleep and play chase with other pets. '
                  'The Frost Penguin belly-slides on snow and ice.'),
}
for pid, (name, talent, desc) in PETS.items():
    TAMACON[pid] = (name, f'Lives in {FOUND[pid]}.\n\nTalent - {talent}: {desc}\n\nFavorite treat: {TREAT[pid]}.\n\n'
                          f'Fights with {FIGHT[pid]}.\n\n{EXTRA[pid]}')
lang['info.tamacraft.tamacraft_heart'] = 'Tames a wild pet. Pets live in structures: desert pyramids, jungle temples, ocean monuments, igloos, nether fortresses, ancient cities, end cities, trail ruins, mineshafts, swamp huts, trial chambers and woodland mansions. Not every structure has one!'
lang['info.tamacraft.tamacon'] = 'The in-game guide: everything about the pets, their care, controls, toys, food and furniture. Right-click to read.'
lang['info.tamacraft.tama_pager'] = 'You get one for free when you tame your first pet. Right-click your pet: stay / follow. Use it in the air: screen of your nearest pet. It beeps when a pet needs you.'
lang['info.tamacraft.treat_dispenser'] = 'Fill it with treats or pet food, then give it a redstone pulse: it shoots a treat to the hungriest pet nearby, and the pet catches it.'
lang['info.tamacraft.pet_incubator'] = 'Put a Tama Egg in: after thirty seconds your pet hatches fully healed and rested.'
lang['info.tamacraft.toy_box'] = 'Nine slots for toys. Bored pets open it and play with what is inside.'
lang['info.tamacraft.pet_flap'] = 'For a one-block hole in a wall: your pets walk through, everyone else is blocked.'
lang['info.tamacraft.pet_portrait'] = 'Click it with an empty hand to paint your nearest pet (click again for the next one). Click it with a dye to change the backdrop.'
lang['info.tamacraft.egg_lamp'] = 'A glowing night light. Click it to switch it on and off, click it with a dye to change its colour.'
lang['info.tamacraft.pet_bed'] = 'Pets sleep in it at night or when they are tired. Click it with a dye to change its colour.'
lang['info.tamacraft.pet_basket'] = 'Pets sleep in it at night or when they are tired. Click it with a dye to change the cushion.'
lang['info.tamacraft.plush'] = 'Click it to squeeze it. Lonely pets cuddle plushies, and a pet sleeping next to a plush of its own kind rests faster.'
lang['info.tamacraft.tama_egg'] = 'A tamed pet that fainted curls up into this egg. Use it on a block to wake the pet up again, with everything it had.'
for pid, (name, talent, desc) in PETS.items():
    lang[f'info.tamacraft.pet.{pid}'] = f'The {name} lives in {FOUND[pid]}. Tame it with a Tamacraft Heart. Talent - {talent}: {desc} Favorite treat: {TREAT[pid]}.'
for cid, (title, text) in TAMACON.items():
    lang[f'tamacon.tamacraft.{cid}.title'] = title
    lang[f'tamacon.tamacraft.{cid}'] = text

lang.update({
    'advancements.tamacraft.root.title': 'Tamacraft',
    'advancements.tamacraft.root.description': 'Get a Tamacraft Heart. Rare pets hide in pyramids, temples, igloos, monuments and more...',
    'advancements.tamacraft.first_friend.title': 'A New Best Friend',
    'advancements.tamacraft.first_friend.description': 'Tame a pet with a Tamacraft Heart',
    'advancements.tamacraft.pager.title': 'Beep Beep!',
    'advancements.tamacraft.pager.description': 'Get a Tama Pager to check on your pets',
    'advancements.tamacraft.all_pets.title': "Gotta Pet 'Em All",
    'advancements.tamacraft.all_pets.description': 'Tame all ten pets',
})
subs = os.path.join(REPO, 'tools/sfx/subtitles_en_us.json')
if os.path.exists(subs):
    lang.update(json.load(open(subs)))

os.makedirs(os.path.join(ASSETS, 'lang'), exist_ok=True)
with open(os.path.join(ASSETS, 'lang/en_us.json'), 'w') as f:
    json.dump(lang, f, indent=2, ensure_ascii=False)


# ------------------------------------------------------------------ recipes

def shaped(name, pattern, key, result, count=1):
    return name, {'type': 'minecraft:crafting_shaped', 'key': key, 'pattern': pattern,
                  'result': {'id': result, 'count': count} if count > 1 else {'id': result}}


def shapeless(name, ingredients, result, count=1):
    return name, {'type': 'minecraft:crafting_shapeless', 'ingredients': ingredients,
                  'result': {'id': result, 'count': count} if count > 1 else {'id': result}}


T = 'tamacraft:'
RECIPES = [
    shaped('tamacraft_heart', ['R R', 'RAR', ' R '], {'R': 'minecraft:red_dye', 'A': 'minecraft:amethyst_shard'}, T + 'tamacraft_heart'),
    shapeless('tamacon', ['minecraft:book', 'minecraft:pink_dye', 'minecraft:redstone'], T + 'tamacon'),
    shaped('tama_pager', [' N ', 'NGN', 'NRN'], {'N': 'minecraft:iron_nugget', 'G': 'minecraft:glass_pane', 'R': 'minecraft:redstone'}, T + 'tama_pager'),
    shaped('pet_brush', ['WWW', ' S '], {'W': '#minecraft:wool', 'S': 'minecraft:stick'}, T + 'pet_brush'),
    shaped('laser_pointer', ['  R', ' I ', 'I  '], {'R': 'minecraft:redstone_torch', 'I': 'minecraft:iron_ingot'}, T + 'laser_pointer'),
    shaped('squeaky_ball', [' W ', 'WSW', ' W '], {'W': '#minecraft:wool', 'S': 'minecraft:slime_ball'}, T + 'squeaky_ball', 2),
    shaped('feather_wand', ['  F', ' SF', 'S  '], {'F': 'minecraft:feather', 'S': 'minecraft:stick'}, T + 'feather_wand'),
    shapeless('pet_kibble', ['minecraft:wheat', '#minecraft:meat'], T + 'pet_kibble', 4),
    shapeless('pet_kibble_from_fish', ['minecraft:wheat', '#minecraft:fishes'], T + 'pet_kibble', 4),
    shapeless('fish_crackers', ['minecraft:wheat', 'minecraft:wheat', 'minecraft:cod'], T + 'fish_crackers', 3),
    shapeless('fish_crackers_from_salmon', ['minecraft:wheat', 'minecraft:wheat', 'minecraft:salmon'], T + 'fish_crackers', 3),
    shapeless('dragon_fruit', ['minecraft:cactus', 'minecraft:sweet_berries', 'minecraft:sugar'], T + 'dragon_fruit', 2),
    shapeless('ember_jerky', ['minecraft:cooked_beef', 'minecraft:blaze_powder'], T + 'ember_jerky', 3),
    shapeless('ember_jerky_from_magma', ['minecraft:cooked_porkchop', 'minecraft:magma_cream'], T + 'ember_jerky', 3),
    shapeless('rock_candy', ['minecraft:sugar', 'minecraft:amethyst_shard', 'minecraft:stick'], T + 'rock_candy', 2),
    shapeless('glow_gummy', ['minecraft:glow_berries', 'minecraft:slime_ball', 'minecraft:sugar'], T + 'glow_gummy', 3),
    shapeless('golden_biscuit', ['minecraft:wheat', 'minecraft:gold_nugget', 'minecraft:gold_nugget', 'minecraft:honey_bottle'], T + 'golden_biscuit', 2),
    shaped('pet_bed', ['   ', 'WCW', 'PPP'], {'W': '#minecraft:wool', 'C': '#minecraft:wool_carpets', 'P': '#minecraft:planks'}, T + 'pet_bed'),
    shaped('pet_basket', ['B B', 'BWB', 'BBB'], {'B': 'minecraft:bamboo', 'W': '#minecraft:wool'}, T + 'pet_basket'),
    shaped('dragon_nest', ['H H', 'FEF', 'HHH'], {'H': 'minecraft:hay_block', 'F': 'minecraft:feather', 'E': 'minecraft:egg'}, T + 'dragon_nest'),
    # a bone in the bowl: plain clay balls in a V are another mod's cup (Dawn of Time)
    shaped('food_bowl', ['CBC', ' C '], {'C': 'minecraft:clay_ball', 'B': 'minecraft:bone'}, T + 'food_bowl'),
    shaped('pet_bath', ['P P', 'IWI', 'PPP'], {'P': '#minecraft:planks', 'I': 'minecraft:iron_ingot', 'W': 'minecraft:water_bucket'}, T + 'pet_bath'),
    shaped('bouncy_mushroom', ['RRR', 'SMS', ' M '], {'R': 'minecraft:red_mushroom_block', 'S': 'minecraft:slime_ball', 'M': 'minecraft:mushroom_stem'}, T + 'bouncy_mushroom'),
    shaped('running_wheel', ['SPS', 'PCP', 'SPS'], {'S': 'minecraft:stick', 'P': '#minecraft:planks', 'C': 'minecraft:copper_ingot'}, T + 'running_wheel'),
    shaped('scratching_post', [' C ', ' S ', 'CPC'], {'C': '#minecraft:wool_carpets', 'S': 'minecraft:string', 'P': '#minecraft:planks'}, T + 'scratching_post'),
    shaped('pet_house', [' B ', 'BPB', 'P P'], {'B': 'minecraft:bricks', 'P': '#minecraft:planks'}, T + 'pet_house'),
    shapeless('egg_lamp', ['minecraft:egg', 'minecraft:torch', 'minecraft:glass_pane', 'minecraft:pink_dye'], T + 'egg_lamp'),
    shaped('pet_portrait', ['SSS', 'SPS', 'SGS'], {'S': 'minecraft:stick', 'P': 'minecraft:painting', 'G': 'minecraft:gold_nugget'}, T + 'pet_portrait'),
    shaped('toy_box', ['PYP', 'PCP'], {'P': '#minecraft:planks', 'Y': 'minecraft:yellow_dye', 'C': 'minecraft:chest'}, T + 'toy_box'),
    shaped('pet_flap', ['P P', 'PLP', 'P P'], {'P': '#minecraft:planks', 'L': 'minecraft:leather'}, T + 'pet_flap'),
    shapeless('treat_dispenser', ['minecraft:dispenser', 'minecraft:glass', 'minecraft:red_dye', T + 'pet_kibble'], T + 'treat_dispenser'),
    shaped('pet_incubator', ['GGG', 'GTG', 'CRC'], {'G': 'minecraft:glass', 'T': 'minecraft:torch', 'C': 'minecraft:copper_ingot',
                                                    'R': 'minecraft:redstone'}, T + 'pet_incubator'),
]
PLUSH_CORE = {
    'desert_dragon': 'minecraft:cactus', 'jungle_dragon': 'minecraft:vine', 'tide_dragon': 'minecraft:prismarine_shard',
    'frost_penguin': 'minecraft:snowball', 'ember_pup': 'minecraft:blaze_powder', 'sculk_wisp': 'minecraft:sculk',
    'void_kitten': 'minecraft:ender_pearl', 'pebble_golem': 'minecraft:flint', 'hex_toad': 'minecraft:lily_pad', 'mimic': 'minecraft:chest',
}
for _pid in PETS:
    RECIPES.append(shaped(f'{_pid}_plush', [' W ', 'WXW', ' W '], {'W': '#minecraft:wool', 'X': PLUSH_CORE[_pid]}, T + f'{_pid}_plush'))
os.makedirs(os.path.join(DATA, 'recipe'), exist_ok=True)
for name, body in RECIPES:
    with open(os.path.join(DATA, 'recipe', name + '.json'), 'w') as f:
        json.dump(body, f, indent=2)


def ingredients(body):
    if body['type'] == 'minecraft:crafting_shaped':
        return list(body['key'].values())
    return body['ingredients']


# recipe-book unlocks (vanilla style): a recipe shows up once you hold one of its ingredients
for name, body in RECIPES:
    criteria = {'has_the_recipe': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipes': T + name}}}
    for ing in dict.fromkeys(ingredients(body)):
        key = 'has_' + ing.replace('#', '').split(':')[1].replace('/', '_')
        criteria[key] = {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': ing}]}}
    adv = {'parent': 'minecraft:recipes/root', 'criteria': criteria, 'requirements': [list(criteria)],
           'rewards': {'recipes': [T + name]}}
    os.makedirs(os.path.join(DATA, 'advancement/recipes/misc'), exist_ok=True)
    with open(os.path.join(DATA, 'advancement/recipes/misc', name + '.json'), 'w') as f:
        json.dump(adv, f, indent=2)
print('lang keys:', len(lang), 'recipes:', len(RECIPES))


# ------------------------------------------------------------------ tags

def tag(path, values):
    full = os.path.join(DATA, 'tags', path + '.json') if ':' not in path else None
    if full is None:
        ns, rest = path.split(':')
        full = os.path.join(REPO, 'src/main/resources/data', ns, 'tags', rest + '.json')
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w') as f:
        json.dump({'values': values}, f, indent=2)


def opt(i):
    return {'id': i, 'required': False}


# what each diet eats besides kibble and treats: vanilla plus the c:foods conventions, so modded food counts too
DIETS = {
    'meat': ['#minecraft:meat', opt('#c:foods/raw_meat'), opt('#c:foods/cooked_meat')],
    'fish': ['#minecraft:fishes', opt('#c:foods/raw_fish'), opt('#c:foods/cooked_fish')],
    'plant': ['minecraft:sweet_berries', 'minecraft:apple', 'minecraft:melon_slice', 'minecraft:carrot', 'minecraft:beetroot',
              'minecraft:glow_berries', opt('#c:foods/fruit'), opt('#c:foods/vegetable'), opt('#c:foods/berry')],
    'sweet': ['minecraft:cookie', 'minecraft:honey_bottle', 'minecraft:sweet_berries', 'minecraft:glow_berries', 'minecraft:pumpkin_pie',
              opt('#c:foods/candy'), opt('#c:foods/cookie'), opt('#c:foods/pie'), opt('#c:foods/berry')],
    'mineral': ['minecraft:flint', 'minecraft:amethyst_shard', 'minecraft:clay_ball', 'minecraft:quartz'],
}
for diet, values in DIETS.items():
    tag(f'item/diet/{diet}', values)

# where the pets live (PetSpawns: one rule per tag); look-alikes from structure mods are optional entries
# (Repurposed Structures, Dungeons and Taverns, Explorations, Moog's structures: all in the Dreamcraft pack)
RS = 'repurposed_structures:'
HOMES = {
    'desert_dragon': ['minecraft:desert_pyramid', opt(RS + 'pyramid_badlands')],
    'jungle_dragon': ['minecraft:jungle_pyramid', opt(RS + 'pyramid_jungle'), opt('explorations:jungle_temple')],
    'tide_dragon': ['minecraft:monument'] + [opt(RS + 'monument_' + k) for k in ['desert', 'icy', 'jungle']],
    'frost_penguin': ['minecraft:igloo', opt(RS + 'igloo_stone'), opt(RS + 'pyramid_icy'), opt(RS + 'pyramid_snowy'),
                      opt('mvs:small_igloo'), opt('mvs:medium_igloo_1'), opt('mvs:medium_igloo_2')],
    'ember_pup': ['minecraft:fortress', opt(RS + 'temple_nether_basalt'), opt('mns:mega_fortress')],
    'sculk_wisp': ['minecraft:ancient_city', opt(RS + 'ancient_city_nether'), opt(RS + 'ancient_city_end'), opt(RS + 'ancient_city_ocean')],
    'void_kitten': ['minecraft:end_city', opt(RS + 'pyramid_end'), opt('nova_structures:end_castle')],
    'pebble_golem': ['minecraft:trail_ruins'],
    'pebble_golem_mineshaft': ['minecraft:mineshaft', 'minecraft:mineshaft_mesa'] + [opt(RS + 'mineshaft_' + k) for k in
                               ['birch', 'dark_forest', 'desert', 'icy', 'jungle', 'ocean', 'savanna', 'stone', 'swamp', 'taiga',
                                'dappled', 'pale_garden']],
    'hex_toad': ['minecraft:swamp_hut'] + [opt(RS + 'witch_hut_' + k) for k in
                 ['oak', 'taiga', 'birch', 'dark_forest', 'giant_tree_taiga', 'mangrove', 'dappled']]
                + [opt('nova_structures:mangrove_witch_hut'), opt('nova_structures:dappled_witch_hut')],
    'mimic': ['minecraft:trial_chambers'],
    'mimic_mansion': ['minecraft:mansion'] + [opt(RS + 'mansion_' + k) for k in
                      ['birch', 'dappled', 'desert', 'jungle', 'mangrove', 'oak', 'savanna', 'snowy', 'taiga']],
}
for rule, values in HOMES.items():
    tag(f'worldgen/structure/pet_home/{rule}', values)

# the right tool mines furniture faster (none is needed: everything drops by hand)
tag('minecraft:block/mineable/axe', [T + b for b in ['pet_basket', 'pet_bath', 'bouncy_mushroom', 'running_wheel', 'scratching_post',
                                                    'pet_house', 'pet_portrait', 'toy_box', 'pet_flap']])
tag('minecraft:block/mineable/pickaxe', [T + b for b in ['food_bowl', 'treat_dispenser', 'pet_incubator']])
tag('minecraft:block/mineable/hoe', [T + 'dragon_nest'])
print('tags written')


# ------------------------------------------------------------------ loot tables, plush assets, dyed item models
# Runs after tools/sprites/build.py (which draws the furniture): this part only adds what depends on colours and plushies.

DYES = [('white', 0xF9FFFE), ('orange', 0xF9801D), ('magenta', 0xC74EBD), ('light_blue', 0x3AB3DA), ('yellow', 0xFED83D),
        ('lime', 0x80C71F), ('pink', 0xF38BAA), ('gray', 0x474F52), ('light_gray', 0x9D9D97), ('cyan', 0x169C9C),
        ('purple', 0x8932B8), ('blue', 0x3C44AA), ('brown', 0x835432), ('green', 0x5E7C16), ('red', 0xB02E26), ('black', 0x1D1D21)]
WHITEN = {'fabric': 0.0, 'lamp': 0.3, 'pastel': 0.55}   # the same as Dyeing.FABRIC / LAMP / PASTEL


def tint(rgb, whiten):
    """Dyeing.tint: ARGB.srgbLerp(whiten, dye, white), opaque, as the signed int item models want."""
    import numpy as np
    out = 0xFF
    for shift in (16, 8, 0):
        c = (rgb >> shift) & 0xFF
        out = (out << 8) | (c + int(np.floor(np.float32(whiten) * np.float32(255 - c))))
    return out - (1 << 32)


DYED = {'pet_bed': ('color', 'fabric', 'red'), 'pet_basket': ('color', 'fabric', 'light_blue'),
        'egg_lamp': ('color', 'lamp', 'pink'), 'pet_portrait': ('backdrop', 'pastel', 'pink')}


def write(path, body):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(body, f, indent=2)


def loot(bid, copy=None):
    entry = {'type': 'minecraft:item', 'name': T + bid}
    if copy:
        entry['modifier'] = [{'type': 'minecraft:copy_state', 'block': T + bid, 'properties': [copy]}]   # 26.x: was functions
    write(os.path.join(DATA, 'loot_table/blocks', bid + '.json'),
          {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [entry], 'rolls': 1}],
           'random_sequence': f'tamacraft:blocks/{bid}'})


for bid in ['egg_lamp', 'pet_portrait', 'toy_box', 'pet_flap', 'treat_dispenser', 'pet_incubator', 'pet_bed', 'pet_basket']:
    loot(bid, DYED[bid][0] if bid in DYED else None)
for pid in PETS:
    loot(f'{pid}_plush')

# dyed items: the inventory icon shows the colour the block had (copy_state above)
for bid, (prop, kind, default) in DYED.items():
    path = os.path.join(ASSETS, 'items', bid + '.json')
    if not os.path.exists(path):
        continue
    base = json.load(open(path))['model']
    while base.get('type') == 'minecraft:select':      # already generated: take the fallback
        base = base['fallback']
    model = base['model']

    def case(rgb):
        return {'type': 'minecraft:model', 'model': model, 'tints': [{'type': 'minecraft:constant', 'value': tint(rgb, WHITEN[kind])}]}

    write(path, {'model': {'type': 'minecraft:select', 'property': 'minecraft:block_state', 'block_state_property': prop,
                           'cases': [{'when': name, 'model': case(rgb)} for name, rgb in DYES],
                           'fallback': case(dict(DYES)[default])}})

# plushies: drawn by PlushRenderer / the tamacraft:plush item model from the pet's own model
PLUSH_WOOL = {'desert_dragon': 'yellow', 'jungle_dragon': 'lime', 'tide_dragon': 'cyan', 'frost_penguin': 'black',
              'ember_pup': 'orange', 'sculk_wisp': 'cyan', 'void_kitten': 'magenta', 'pebble_golem': 'gray', 'hex_toad': 'green',
              'mimic': 'yellow'}
# As an item it stands upright and looks south, like the front of vanilla's chest item, so it takes the turns of that one. (Not
# those of the copper golem statue: that model stands on its head by itself.) Light from the front, else the face would be the
# darkest side in a slot. Fixed: z -0.25, else the frost penguin's flippers would be level with the leather of an item frame.
write(os.path.join(ASSETS, 'models/item/template_plush.json'), {
    'gui_light': 'front',
    'textures': {'particle': 'minecraft:block/white_wool'},
    'display': {
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
        'firstperson_righthand': {'rotation': [0, -45, 0], 'translation': [0, 3.5, 0], 'scale': [0.3, 0.3, 0.3]},
        'firstperson_lefthand': {'rotation': [0, -45, 0], 'translation': [0, 3.5, 0], 'scale': [0.3, 0.3, 0.3]},
        'thirdperson_righthand': {'rotation': [75, 180, 0], 'translation': [0, 1, 1], 'scale': [0.5, 0.5, 0.5]},
        'thirdperson_lefthand': {'rotation': [75, 180, 0], 'translation': [0, 1, 1], 'scale': [0.5, 0.5, 0.5]},
        'on_shelf': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
        'head': {'rotation': [0, 180, 0], 'translation': [0, 14.5, 0], 'scale': [1, 1, 1]},
    }})
# They are all equally high, but ears, wings and tails stick out differently: the scale that fits into a slot, how far it has to
# move to the right and up to be in the middle there, and how far up in an item frame. PlushItemTest checks these numbers.
PLUSH_FIT = {'desert_dragon': (1, 0.35, 3.1, 1.65), 'jungle_dragon': (1, -0.5, 3.9, 2.1), 'tide_dragon': (1, 0.2, 3.4, 1.85),
             'frost_penguin': (1, 0, 2.95, 2.3), 'ember_pup': (0.9, 0.75, 2.4, 1.25), 'sculk_wisp': (1, 0, -1.3, -0.4),
             'void_kitten': (0.9, -1.4, 3.9, 1.7), 'pebble_golem': (1, 0, 3.3, 2.65), 'hex_toad': (0.8, 0.05, 3.15, 1.4),
             'mimic': (1, 0.3, 3.45, 2.65)}
for pid in PETS:
    bid = f'{pid}_plush'
    write(os.path.join(ASSETS, 'blockstates', bid + '.json'), {'variants': {'': {'model': f'tamacraft:block/{bid}'}}})
    write(os.path.join(ASSETS, 'models/block', bid + '.json'), {'textures': {'particle': f'minecraft:block/{PLUSH_WOOL[pid]}_wool'}})
    scale, right, up, frame_up = PLUSH_FIT[pid]
    write(os.path.join(ASSETS, 'models/item', bid + '.json'), {'parent': 'tamacraft:item/template_plush', 'display': {
        'gui': {'rotation': [30, 45, 0], 'translation': [right, up, 0], 'scale': [scale] * 3},
        'fixed': {'rotation': [0, 180, 0], 'translation': [0, frame_up, -0.25], 'scale': [0.75, 0.75, 0.75]}}})
    write(os.path.join(ASSETS, 'items', bid + '.json'), {'model': {
        'type': 'minecraft:special', 'base': f'tamacraft:item/{bid}', 'model': {'type': 'tamacraft:plush', 'species': pid},
        'transformation': {'left_rotation': [0, 0, 0, 1], 'right_rotation': [0, 0, 0, 1], 'scale': [1, -1, -1], 'translation': [0.5, 1.5, 0.5]}}})
print('loot tables, plush assets and dyed item models written')
