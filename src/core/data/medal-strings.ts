type Row = readonly [string, string, string];

const copy = {
  pehli_jeet: [
    ['Pehli Jeet', 'पहली जीत', 'First Win'],
    ['Koi bhi mission jeeto.', 'कोई भी मिशन जीतें।', 'Win any mission.'],
  ],
  sher_choti: [
    ['Sher Choti', 'शेर चोटी', 'Sher Choti'],
    ['Mission 10 jeeto.', 'मिशन 10 जीतें।', 'Win mission 10.'],
  ],
  tilak: [
    ['Operation Tilak', 'ऑपरेशन तिलक', 'Operation Tilak'],
    ['Mission 20 jeeto.', 'मिशन 20 जीतें।', 'Win mission 20.'],
  ],
  taare_15: [
    ['15 Taare', '15 तारे', '15 Stars'],
    ['Kul 15 taare paao.', 'कुल 15 तारे पाएँ।', 'Earn 15 stars in total.'],
  ],
  taare_30: [
    ['30 Taare', '30 तारे', '30 Stars'],
    ['Kul 30 taare paao.', 'कुल 30 तारे पाएँ।', 'Earn 30 stars in total.'],
  ],
  taare_45: [
    ['45 Taare', '45 तारे', '45 Stars'],
    ['Kul 45 taare paao.', 'कुल 45 तारे पाएँ।', 'Earn 45 stars in total.'],
  ],
  taare_60: [
    ['Saare Taare', 'सारे तारे', 'All the Stars'],
    ['Saare 60 taare paao.', 'सारे 60 तारे पाएँ।', 'Earn all 60 stars.'],
  ],
  dher_100: [
    ['Sau Dher', 'सौ ढेर', 'One Hundred'],
    ['Kul 100 dushman haraao.', 'कुल 100 दुश्मनों को हराएँ।', 'Defeat 100 enemies in total.'],
  ],
  dher_1000: [
    ['Hazaar Dher', 'हज़ार ढेर', 'One Thousand'],
    ['Kul 1,000 dushman haraao.', 'कुल 1,000 दुश्मनों को हराएँ।', 'Defeat 1,000 enemies in total.'],
  ],
  dher_5000: [
    ['Paanch Hazaar', 'पाँच हज़ार', 'Five Thousand'],
    ['Kul 5,000 dushman haraao.', 'कुल 5,000 दुश्मनों को हराएँ।', 'Defeat 5,000 enemies in total.'],
  ],
  dher_20000: [
    ['Bees Hazaar', 'बीस हज़ार', 'Twenty Thousand'],
    ['Kul 20,000 dushman haraao.', 'कुल 20,000 दुश्मनों को हराएँ।', 'Defeat 20,000 enemies in total.'],
  ],
  dher_run_500: [
    ['Ek Daud Me 500', 'एक दौड़ में 500', '500 in One Run'],
    ['Ek mission mein 500 dushman haraao.', 'एक मिशन में 500 दुश्मनों को हराएँ।', 'Defeat 500 enemies in one mission.'],
  ],
  dher_run_1000: [
    ['Ek Daud Me 1000', 'एक दौड़ में 1000', '1,000 in One Run'],
    ['Ek mission mein 1,000 dushman haraao.', 'एक मिशन में 1,000 दुश्मनों को हराएँ।', 'Defeat 1,000 enemies in one mission.'],
  ],
  bunker_20: [
    ['Bunker Tod', 'बंकर तोड़', 'Bunker Breaker'],
    ['Kul 20 bunker todo.', 'कुल 20 बंकर तोड़ें।', 'Destroy 20 bunkers in total.'],
  ],
  sniper_50: [
    ['Sniper Ka Shikaari', 'स्नाइपर का शिकारी', 'Sniper Hunter'],
    ['Kul 50 sniper haraao.', 'कुल 50 स्नाइपरों को हराएँ।', 'Defeat 50 snipers in total.'],
  ],
  top_30: [
    ['Top Khamosh', 'तोप ख़ामोश', 'Silent Guns'],
    ['Kul 30 top wale haraao.', 'कुल 30 तोप वालों को हराएँ।', 'Defeat 30 gun crews in total.'],
  ],
  drone_100: [
    ['Aasman Saaf', 'आसमान साफ़', 'Clear Skies'],
    ['100 drone giraao.', '100 ड्रोन गिराएँ।', 'Bring down 100 drones.'],
  ],
  bhaari_100: [
    ['Bhaari Par Bhaari', 'भारी पर भारी', 'Heavyweight'],
    ['100 bhaari wale haraao.', '100 भारी वालों को हराएँ।', 'Defeat 100 heavy enemies.'],
  ],
  tez_300: [
    ['Tez Se Tez', 'तेज़ से तेज़', 'Faster Still'],
    ['300 tez dushman haraao.', '300 तेज़ दुश्मनों को हराएँ।', 'Defeat 300 runners.'],
  ],
  boss_5: [
    ['Commander Paanch Baar', 'कमांडर पाँच बार', 'Five Bosses'],
    ['Commander ko 5 baar haraao.', 'कमांडर को 5 बार हराएँ।', 'Defeat a Commander 5 times.'],
  ],
  bina_kharonch: [
    ['Bina Kharonch', 'बिना खरोंच', 'Unscathed'],
    ['Bina chot khaaye mission jeeto.', 'बिना चोट खाए मिशन जीतें।', 'Win without taking damage.'],
  ],
  ek_saans: [
    ['Ek Saans Baaki', 'एक साँस बाक़ी', 'Last Breath'],
    ['10 ya kam sehat ke saath jeeto.', '10 या कम सेहत के साथ जीतें।', 'Win with 10 health or less.'],
  ],
  sehatmand_10: [
    ['Sehatmand', 'सेहतमंद', 'Fit for Duty'],
    ['10 mission mein sehat ka taara paao.', '10 मिशनों में सेहत का तारा पाएँ।', 'Earn the health star on 10 missions.'],
  ],
  tezi_10: [
    ['Tezi', 'तेज़ी', 'Quick Finish'],
    ['10 mission mein tezi ka taara paao.', '10 मिशनों में तेज़ी का तारा पाएँ।', 'Earn the speed star on 10 missions.'],
  ],
  teen_taare_10: [
    ['Poore Teen', 'पूरे तीन', 'All Three'],
    ['10 mission mein teen taare paao.', '10 मिशनों में तीन तारे पाएँ।', 'Earn three stars on 10 missions.'],
  ],
  insas_8: [
    ['INSAS Ustaad', 'इंसास उस्ताद', 'INSAS Expert'],
    ['Ek mission mein INSAS level 8 tak le jaao.', 'एक मिशन में इंसास को लेवल 8 तक ले जाएँ।', 'Reach INSAS level 8 in one mission.'],
  ],
  teen_ustaad: [
    ['Teen Hathiyaar Ustaad', 'तीन हथियार उस्ताद', 'Three Weapon Expert'],
    ['Ek mission mein teen hathiyaar level 8 tak le jaao.', 'एक मिशन में तीन हथियार लेवल 8 तक ले जाएँ।', 'Reach level 8 with three weapons in one mission.'],
  ],
  sirf_insas: [
    ['Sirf INSAS', 'सिर्फ़ इंसास', 'INSAS Only'],
    ['Doosra hathiyaar liye bina jeeto.', 'कोई दूसरा हथियार लिए बिना जीतें।', 'Win without taking another weapon.'],
  ],
  poori_toli: [
    ['Poori Toli', 'पूरी टोली', 'Full Squad'],
    ['Ek mission mein chaaron saathi saath lao.', 'एक मिशन में चारों साथी साथ लाएँ।', 'Have all four Saathi in one mission.'],
  ],
  toli_5: [
    ['Mazboot Toli', 'मज़बूत टोली', 'Strong Squad'],
    ['Toli ko level 5 tak le jaao.', 'टोली को लेवल 5 तक ले जाएँ।', 'Raise the squad to level 5.'],
  ],
  akela: [
    ['Akela Hi Kaafi', 'अकेला ही काफ़ी', 'Going Solo'],
    ['Mission 4 ke baad bina saathi jeeto.', 'मिशन 4 के बाद बिना साथी जीतें।', 'Win after mission 4 without a Saathi.'],
  ],
  kandha: [
    ['Kandha', 'कंधा', 'Steady Carry'],
    ['Mission 4 jeeto, uthate waqt chot na khaao.', 'मिशन 4 जीतें। उठाकर ले जाते समय चोट न खाएँ।', 'Win mission 4 without a hit while carrying.'],
  ],
  do_kandhe: [
    ['Do Kandhe', 'दो कंधे', 'Two Shoulders'],
    ['Mission 14 jeeto.', 'मिशन 14 जीतें।', 'Win mission 14.'],
  ],
  pul_band: [
    ['Pul Band', 'पुल बंद', 'Bridge Sealed'],
    ['Pul ka mission jeeto. Kisi ko paar na jaane do.', 'पुल का मिशन जीतें। किसी को पार न जाने दें।', 'Win a bridge mission with no one slipping past.'],
  ],
  patthar_se_bache: [
    ['Patthar Se Bache', 'पत्थर से बचे', 'Boulder Dodger'],
    ['Chadhai jeeto, patthar ki chot se bacho.', 'चढ़ाई जीतें और पत्थर की चोट से बचें।', 'Win a climb without a boulder hit.'],
  ],
  andhere_ka_raja: [
    ['Andhere Ka Raja', 'अँधेरे का राजा', 'Master of the Dark'],
    ['Roshni Gola liye bina mission 5 jeeto.', 'रोशनी गोला लिए बिना मिशन 5 जीतें।', 'Win mission 5 without a flare pickup.'],
  ],
  ghere_se_bahar: [
    ['Ghere Se Bahar', 'घेरे से बाहर', 'Out of the Blast'],
    ['Gole ki chot bina mission 7 jeeto.', 'गोले की चोट से बचकर मिशन 7 जीतें।', 'Win mission 7 without a shell hit.'],
  ],
  endless_5: [
    ['Paanch Minute', 'पाँच मिनट', 'Five Minutes'],
    ['Endless mein 5 minute tiko.', 'एंडलेस में 5 मिनट टिकें।', 'Last 5 minutes in Endless.'],
  ],
  endless_10: [
    ['Das Minute', 'दस मिनट', 'Ten Minutes'],
    ['Endless mein 10 minute tiko.', 'एंडलेस में 10 मिनट टिकें।', 'Last 10 minutes in Endless.'],
  ],
  endless_20: [
    ['Bees Minute', 'बीस मिनट', 'Twenty Minutes'],
    ['Endless mein 20 minute tiko.', 'एंडलेस में 20 मिनट टिकें।', 'Last 20 minutes in Endless.'],
  ],
  roz_7: [
    ['Saat Din', 'सात दिन', 'Seven Days'],
    ['Roz ka inaam 7 baar lo.', 'रोज़ का इनाम 7 बार लें।', 'Collect the daily reward 7 times.'],
  ],
  roz_30: [
    ['Tees Din', 'तीस दिन', 'Thirty Days'],
    ['Roz ka inaam 30 baar lo.', 'रोज़ का इनाम 30 बार लें।', 'Collect the daily reward 30 times.'],
  ],
  azaadi: [
    ['15 August', '15 अगस्त', '15 August'],
    ['15 August ko khelo.', '15 अगस्त को खेलें।', 'Play on 15 August.'],
  ],
  gantantra: [
    ['26 January', '26 जनवरी', '26 January'],
    ['26 January ko khelo.', '26 जनवरी को खेलें।', 'Play on 26 January.'],
  ],
  vijay_diwas: [
    ['Vijay Diwas', 'विजय दिवस', 'Vijay Diwas'],
    ['26 July ko khelo.', '26 जुलाई को खेलें।', 'Play on 26 July.'],
  ],
  shraddhanjali: [
    ['Shraddhanjali', 'श्रद्धांजलि', 'Tribute'],
    ['Shraddhanjali poori padho.', 'श्रद्धांजलि पूरी पढ़ें।', 'Read the tribute to the end.'],
  ],
} satisfies Record<string, readonly [Row, Row]>;

export const MEDAL_STRINGS: Readonly<Record<string, Row>> = {
  'medals.earned': ['Haasil', 'मिले', 'Earned'],
  ...Object.fromEntries(Object.entries(copy).flatMap(([id, [name, how]]) =>
    [[`medal.name.${id}`, name], [`medal.how.${id}`, how]])),
};
