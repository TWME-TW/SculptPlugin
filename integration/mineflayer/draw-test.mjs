import mineflayer from 'mineflayer'
import { Vec3 } from 'vec3'

const port = Number(process.env.SCULPT_E2E_PORT ?? 25599)
const sleep = ms => new Promise(r => setTimeout(r, ms))
const results = []
const check = (ok, label, detail = '') => {
  results.push(ok)
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${label}${detail ? '  :: ' + detail : ''}`)
}
const bot = mineflayer.createBot({ host: '127.0.0.1', port, username: 'SculptE2E', version: '1.21.11', auth: 'offline' })
await new Promise((res, rej) => { const t = setTimeout(() => rej(new Error('spawn timeout')), 60000)
  bot.once('spawn', () => { clearTimeout(t); res() }); bot.once('error', rej); bot.once('kicked', r => rej(new Error('kicked: ' + r))) })
const chat = []
bot.on('messagestr', m => chat.push(m))
async function command (text, expect) {
  chat.length = 0; bot.chat(text)
  for (let i = 0; i < 60; i++) { await sleep(50); const hit = chat.find(expect); if (hit) return hit }
  return ''
}
const probe = text => command('/sculpttest ' + text, m => m.includes('SCULPT_TEST '))
const field = (line, key) => line.match(new RegExp(key + '=([^;]*)'))?.[1]

const X = 20000, Z = 20000, floor = 64
await command('/gamemode creative', m => /Creative/.test(m))
await command(`/tp @s ${X}.5 ${floor + 1} ${Z}.5 0 0`, m => /Teleported/.test(m))
await sleep(2000)
await command(`/fill ${X - 8} ${floor} ${Z - 4} ${X + 8} ${floor} ${Z + 12} minecraft:stone`, m => /Successfully filled/.test(m))
await command(`/fill ${X - 8} ${floor + 1} ${Z - 4} ${X + 8} ${floor + 10} ${Z + 12} minecraft:air`, m => /Successfully filled|No blocks/.test(m))
await command(`/tp @s ${X}.5 ${floor + 1} ${Z}.5 0 0`, m => /Teleported/.test(m))
bot.chat('/sculpt edit on'); await sleep(1500)

// ---- real client input ----
// Clicks need a gap: a held button repeats, and repeats must not count.
const GAP = 500
const aim = async (x, y, z) => { await bot.lookAt(new Vec3(X + x, y, Z + z), true); await sleep(200) }
const right = async () => { bot.activateItem(); await sleep(GAP) }
const left = async (x, y, z) => {
  bot._client.write('block_dig', { status: 0, location: new Vec3(X + x, y, Z + z), face: 1, sequence: 0 })
  await sleep(GAP)
}
const drop = async () => {
  bot._client.write('block_dig', { status: 4, location: new Vec3(0, 0, 0), face: 0, sequence: 0 })
  await sleep(GAP)
}
// Shift + scroll, one notch: down is +1, up is -1. The server puts the slot back.
const scroll = async step => {
  bot.setControlState('sneak', true); await sleep(200)
  bot._client.write('held_item_slot', { slotId: step > 0 ? 1 : 8 }); await sleep(200)
  bot.setControlState('sneak', false); await sleep(300)
}
const draw = () => probe('draw')
const above = () => probe(`cells 2 ${X - 4} ${floor + 1} ${Z + 2} ${X + 5} ${floor + 6} ${Z + 9}`)
const ground = () => probe(`cells 2 ${X - 4} ${floor} ${Z + 2} ${X + 5} ${floor} ${Z + 9}`)
const undo = async () => { bot.chat('/sculpt undo'); await sleep(900) }
const top = floor + 1

let state = await draw()
check(field(state, 'form') === 'CELL' && field(state, 'grid') === '2', 'the editor starts with single cells', state)
await aim(0.25, top, 3.25); await right()
check(/cells=1;/.test(await above()), 'one right-click places one cell')
await undo()

// ---- box ----
await scroll(1)
check(field(await draw(), 'form') === 'BOX', 'Shift + scroll chooses the box')
await aim(-0.75, top, 3.25); await right()
check(field(await draw(), 'placed') === '1' && /cells=0;/.test(await above()), 'the first corner changes nothing')
await aim(0.75, top, 4.25); await right()
let cells = await above()
check(/cells=12;min=6,0,2;max=9,0,4$/.test(cells), 'two right-clicks fill a 4x1x3 box', cells)
await undo()
check(/cells=0;/.test(await above()), 'one undo removes the whole box')

await aim(-0.75, top, 3.25); await right()
await scroll(1); await scroll(1)
await aim(0.75, top, 4.25); await right()
cells = await above()
check(/cells=36;.*max=9,2,4$/.test(cells), 'Shift + scroll while drawing makes the box 3 deep, outwards', cells)
await undo()

await aim(-0.75, top, 3.25)
for (let i = 0; i < 4; i++) { bot.activateItem(); await sleep(200) }
await sleep(GAP)
check(field(await draw(), 'placed') === '1', 'a held button is one click')
await left(-1, floor, 3)
check(field(await draw(), 'placed') === '0' && /cells=0;/.test(await above()), 'the other button cancels')

const before = Number(field(await ground(), 'cells'))
await aim(-0.75, top, 3.25); await left(-1, floor, 3)
await scroll(-1); await scroll(-1)
await aim(0.75, top, 4.25); await left(0, floor, 4)
const after = Number(field(await ground(), 'cells'))
check(before - after === 12, 'two left-clicks carve the box', `${before} -> ${after}`)
await undo()
check(Number(field(await ground(), 'cells')) === before, 'undo restores the floor')

// ---- arc ----
await scroll(1)
check(field(await draw(), 'form') === 'ARC', 'the next form is the arc')
await aim(-1.75, top, 4.25); await right()
await aim(2.25, top, 4.25); await right()
check(field(await draw(), 'placed') === '2', 'both ends are set')
await drop()
check(field(await draw(), 'placed') === '1', 'Q takes back one point')
await aim(2.25, top, 4.25); await right()
await aim(0.25, top + 2.25, 4.25); await right()
cells = await above()
const arcCells = Number(field(cells, 'cells'))
check(/min=4,0,4;max=12,4,4$/.test(cells) && arcCells >= 13 && arcCells <= 25,
  'three clicks, the last in the air, build an upright semicircle', cells)
await undo()

// ---- arc surface ----
await scroll(1)
check(field(await draw(), 'form') === 'ARC_SURFACE', 'the last form is the arc surface')
await aim(-1.75, top, 4.25); await right()
await aim(2.25, top, 4.25); await right()
await aim(0.25, top + 2.25, 4.25); await right()
check(/cells=0;/.test(await above()), 'the arc alone does not build yet')
await aim(0.25, top, 5.75); await right()
cells = await above()
check(/min=4,0,4;max=12,4,7$/.test(cells) && Number(field(cells, 'cells')) === arcCells * 4,
  'the fourth click sweeps the arc 4 cells deep', cells)
await undo()
check(/cells=0;/.test(await above()), 'one undo removes the vault')

console.log(`\n${results.filter(Boolean).length}/${results.length} checks passed`)
bot.quit('done')
process.exitCode = results.every(Boolean) ? 0 : 1
