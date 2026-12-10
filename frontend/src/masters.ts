export interface Field {
  name: string
  label: string
  kind?: 'textarea' | 'decimal' | 'email' | 'lookup'
  /** Lookup type for dropdowns. */
  lookup?: string
  /** Field holding the parent lookup id (state -> country, etc.). */
  parent?: string
  required?: boolean
  maxLength?: number
  /** Digits only, up to this many. */
  digits?: number
  max?: number
  initial?: string
}

export interface Master {
  route: 'items' | 'customers' | 'suppliers'
  title: string
  singular: string
  codeField: string
  nameField: string
  columns: { name: string; label: string }[]
  sections: { title: string; fields: Field[] }[]
  /** Text column -> lookup id column. The server writes the text when the id is set. */
  derived: Record<string, string>
}

const text = (name: string, label: string, maxLength: number, extra: Partial<Field> = {}): Field =>
  ({ name, label, maxLength, ...extra })

const lookup = (name: string, label: string, type: string, parent?: string): Field =>
  ({ name, label, kind: 'lookup', lookup: type, parent })

const decimal = (name: string, label: string, extra: Partial<Field> = {}): Field =>
  ({ name, label, kind: 'decimal', ...extra })

export const itemMaster: Master = {
  route: 'items',
  title: 'Item Master',
  singular: 'Item',
  codeField: 'itemCode',
  nameField: 'itemName',
  columns: [
    { name: 'itemCode', label: 'Item Code' },
    { name: 'itemName', label: 'Item Name' },
    { name: 'material', label: 'Material' },
    { name: 'uom', label: 'UOM' },
    { name: 'hsnCode', label: 'HSN Code' },
    { name: 'gstRate', label: 'GST %' },
    { name: 'sellingPrice', label: 'Selling Price' },
  ],
  sections: [
    {
      title: 'Identification',
      fields: [
        text('itemCode', 'Item Code', 255, { required: true }),
        text('itemName', 'Item Name', 255, { required: true }),
        text('itemType', 'Item Type', 100),
        text('itemSubType', 'Item Sub Type', 100),
        text('drawingNo', 'Drawing No', 50),
        text('specification', 'Specification', 500, { kind: 'textarea' }),
      ],
    },
    {
      title: 'Classification and Material',
      fields: [
        lookup('categoryId', 'Category', 'categories'),
        lookup('subCategoryId', 'Sub Category', 'sub-categories', 'categoryId'),
        lookup('manufacturerId', 'Manufacturer Name', 'manufacturers'),
        text('material', 'Material', 255),
        text('rawMaterial', 'Raw Material', 50),
        lookup('colourId', 'Colour', 'colours'),
        lookup('unitId', 'Unit (UOM)', 'units'),
      ],
    },
    {
      title: 'Tax and Pricing',
      fields: [
        text('hsnCode', 'HSN Code', 255),
        decimal('gstRate', 'GST Rate (%)', { max: 100, initial: '0' }),
        decimal('purchaseCost', 'Purchase Cost', { initial: '0' }),
        decimal('sellingPrice', 'Selling Price'),
      ],
    },
    {
      title: 'Entry Details',
      fields: [lookup('userId', 'User', 'users'), lookup('branchId', 'Login Branch', 'branches')],
    },
  ],
  derived: { color: 'colourId', uom: 'unitId', username: 'userId', loginBranch: 'branchId' },
}

function partyMaster(
  route: 'customers' | 'suppliers',
  singular: string,
  prefix: 'cust' | 'supp',
  typeField: Field,
  extraGeneral: Field[],
  phone: { pinCode: Partial<Field>; telephone: Partial<Field>; mobile: Partial<Field> },
): Master {
  return {
    route,
    title: `${singular} Master`,
    singular,
    codeField: `${prefix}Code`,
    nameField: `${prefix}Name`,
    columns: [
      { name: `${prefix}Code`, label: `${singular} Code` },
      { name: `${prefix}Name`, label: `${singular} Name` },
      { name: 'contactPerson', label: 'Contact Person' },
      { name: 'city', label: 'City' },
      { name: 'state', label: 'State' },
      { name: 'mobile', label: 'Mobile' },
      { name: 'gstin', label: 'GSTIN' },
    ],
    sections: [
      {
        title: 'General',
        fields: [
          text(`${prefix}Code`, `${singular} Code`, 255, { required: true }),
          text(`${prefix}Name`, `${singular} Name`, 255, { required: true }),
          typeField,
          text('contactPerson', 'Contact Person', 255),
          text('gstin', 'GSTIN', 20),
          ...extraGeneral,
        ],
      },
      {
        title: 'Address',
        fields: [
          text('address1', 'Address 1', 500),
          text('address2', 'Address 2', 500),
          lookup('countryId', 'Country', 'countries'),
          lookup('stateId', 'State', 'states', 'countryId'),
          lookup('cityId', 'City', 'cities', 'stateId'),
          text('pinCode', 'Pin Code', 20, phone.pinCode),
        ],
      },
      {
        title: 'Contact',
        fields: [
          text('emailId', 'Email ID', 255, { kind: 'email' }),
          text('telephone', 'Telephone', 20, phone.telephone),
          text('mobile', 'Mobile', 20, phone.mobile),
          text('fax', 'Fax', 50),
          text('website', 'Website', 255),
        ],
      },
      {
        title: 'Branch and Remarks',
        fields: [
          text('branch', 'Branch', 150),
          lookup('branchId', 'Login Branch', 'branches'),
          lookup('loginUserId', 'Login User', 'users'),
          text('remarks', 'Remarks', 5000, { kind: 'textarea' }),
        ],
      },
    ],
    derived: { city: 'cityId', state: 'stateId', country: 'countryId', username: 'loginUserId', loginBranch: 'branchId' },
  }
}

export const customerMaster = partyMaster(
  'customers', 'Customer', 'cust',
  lookup('customerTypeId', 'Customer Type', 'customer-types'),
  [lookup('consigneeId', 'Consignee', 'consignees')],
  { pinCode: {}, telephone: {}, mobile: {} },
)

export const supplierMaster = partyMaster(
  'suppliers', 'Supplier', 'supp',
  lookup('suppTypeId', 'Supplier Type', 'supplier-types'),
  [],
  {
    // No maxLength here: the browser would silently cut extra digits. Validation rejects them instead.
    pinCode: { digits: 6, maxLength: undefined },
    telephone: { digits: 18, maxLength: undefined },
    mobile: { digits: 10, maxLength: undefined },
  },
)

export const masters = [itemMaster, customerMaster, supplierMaster]
