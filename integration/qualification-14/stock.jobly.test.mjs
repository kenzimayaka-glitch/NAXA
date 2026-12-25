import assert from 'node:assert/strict'
import {test} from 'node:test'
import * as stock from '../NAXA/src/lib/importStock.ts'

test("a purchase price alone cannot become a sales price", () => {
  for (const name of ["Prix achat", "Prix d'achat (FCFA)", "Prix d’achat XAF", "Purchase price", "Unit cost"]) {
    const fields = stock.suggererColonnesStock(["Désignation", name, "Quantité"])
    assert.equal(fields.purchaseCost, name)
    assert.equal(fields.price, undefined)
  }
})

test("barcode-only items keep their physical stock", () => {
  const fields = stock.suggererColonnesStock(["EAN13", "Stock", "Prix achat", "Prix de vente"])
  assert.deepEqual(fields, {barcode:"EAN13", quantity:"Stock", purchaseCost:"Prix achat", price:"Prix de vente"})
  const [row] = stock.convertirLignesStock([{EAN13:"0012345678901", Stock:14, "Prix achat":"2 500", "Prix de vente":"3 900"}], fields)
  assert.equal(row.name,"")
  assert.equal(row.barcode,"0012345678901")
  assert.equal(row.price,3900)
  assert.equal(row.purchaseCost,2500)
  assert.equal(row.quantity,14)
  assert.deepEqual(stock.validerLigneImportStock(row),[])
})

test("compatible historical headers, even with reordered columns", () => {
  for (const name of ["Médicament","Désignation","Article","Libellé","Produit","Nom"]) {
    for (const price of ["Prix","PU","PrixVente","PrixDeVente","PV TTC","Tarif"]) {
      const cols = ["QteStock", price, "Dosage", "DatePeremption", name, "Lot"]
      const mapping = {name, price, dosage:"Dosage", quantity:"QteStock", expiry:"DatePeremption", batch:"Lot"}
      assert.deepEqual(stock.suggererColonnesStock(cols),mapping)
      assert.deepEqual(stock.suggererColonnesStock(cols.reverse()),mapping)
    }
  }
})

test("retain mandatory expiry, quantity and independent verification", () => {
  const values = { Article:"Exemple", Lot:"QA", DLC:"29/02/2027", Stock:"2,5" }
  const [row] = stock.convertirLignesStock([values], stock.suggererColonnesStock(Object.keys(values)))
  assert.equal(row.expiry, null)
  assert.equal(stock.validerLigneImportStock(row).length, 2)
  const ref = {id:"01",nom:"Exemple",dosage:"5 mg",code_barre:"01234567890"}
  assert.equal(stock.verifierCorrespondanceIA({...row, dosage:"10 mg",barcode:ref.code_barre},ref).accepted,false)
})
