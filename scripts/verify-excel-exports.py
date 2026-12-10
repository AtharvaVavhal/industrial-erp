#!/usr/bin/env python3
"""Independently read browser downloads with openpyxl and compare every API field.

Usage: python3 scripts/verify-excel-exports.py e2e/artifacts/excel/manifest.json
Uses an already-installed openpyxl; it is not an application dependency.
"""
import json
import sys
from datetime import datetime
from decimal import Decimal
from pathlib import Path
from zipfile import ZipFile
from xml.etree import ElementTree as ET

from openpyxl import load_workbook

COMMON = {
    "id": "ID", "contactPerson": "Contact Person", "branch": "Branch",
    "address1": "Address 1", "address2": "Address 2", "city": "City", "state": "State",
    "country": "Country", "pinCode": "PIN Code", "emailId": "Email ID", "telephone": "Telephone",
    "mobile": "Mobile", "fax": "Fax", "website": "Website", "gstin": "GSTIN", "remarks": "Remarks",
    "username": "Login User", "loginBranch": "Login Branch", "systemEntryDate": "System Entry Date",
    "cityId": "City ID", "stateId": "State ID", "countryId": "Country ID",
    "branchId": "Login Branch ID", "loginUserId": "Login User ID",
}
FIELDS = {
    "items": dict(zip(
        ["id", "itemCode", "itemName", "material", "itemType", "itemSubType", "color", "uom", "hsnCode",
         "gstRate", "purchaseCost", "sellingPrice", "username", "loginBranch", "rawMaterial", "drawingNo",
         "specification", "systemEntryDate", "categoryId", "subCategoryId", "manufacturerId", "colourId",
         "unitId", "userId", "branchId"],
        ["ID", "Item Code", "Item Name", "Material", "Item Type", "Item Sub Type", "Colour", "Unit (UOM)", "HSN Code",
         "GST Rate (%)", "Purchase Cost", "Selling Price", "User", "Login Branch", "Raw Material", "Drawing No",
         "Specification", "System Entry Date", "Category ID", "Sub Category ID", "Manufacturer ID", "Colour ID",
         "Unit ID", "User ID", "Login Branch ID"])),
    "customers": {**COMMON, "custCode": "Customer Code", "custName": "Customer Name",
                  "customerTypeId": "Customer Type ID", "consigneeId": "Consignee ID"},
    "suppliers": {**COMMON, "suppCode": "Supplier Code", "suppName": "Supplier Name", "suppTypeId": "Supplier Type ID"},
}
NS = {"s": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}


def verify(manifest_path):
    path = Path(manifest_path)
    manifest = json.loads(path.read_text())
    for export in manifest:
        file = path.parent / export["file"]
        route, records = export["route"], export["records"]
        assert ZipFile(file).testzip() is None
        with ZipFile(file) as archive:
            for name in archive.namelist():
                if name.startswith("xl/worksheets/"):
                    assert not ET.fromstring(archive.read(name)).findall(".//s:f", NS), name
        workbook = load_workbook(file)
        expected_sheets = ["Item Master", "Customer Mappings", "Supplier Mappings"] if route == "items" else [
            "Customer Master" if route == "customers" else "Supplier Master"]
        assert workbook.sheetnames == expected_sheets
        sheet = workbook.active
        headers = {cell.value: cell.column for cell in sheet[1]}
        assert len(headers) == sheet.max_column
        assert set(FIELDS[route].values()) <= headers.keys()
        assert sheet.max_row == len(records) + 1, (file, sheet.max_row, len(records))
        for row, record in enumerate(records, 2):
            assert set(record) - {"customers", "suppliers", "version"} == FIELDS[route].keys()
            for field, heading in FIELDS[route].items():
                cell, expected = sheet.cell(row, headers[heading]), record[field]
                actual = cell.value
                if expected is None:
                    assert actual is None, (file, heading, actual)
                elif field == "systemEntryDate":
                    assert datetime.fromisoformat(actual) == datetime.fromisoformat(expected)
                elif field in ("purchaseCost", "sellingPrice", "gstRate"):
                    assert Decimal(str(actual)) == Decimal(str(expected)), (file, heading, actual, expected)
                    assert cell.number_format == ("@" if cell.data_type == "s" else "#,##0.00")
                else:
                    assert actual == expected, (file, row, heading, actual, expected)
                    if isinstance(expected, str):
                        assert cell.data_type == "s", (file, heading, cell.data_type)
        if route == "items":
            for title, field, label in [("Customer Mappings", "customers", "Customer"), ("Supplier Mappings", "suppliers", "Supplier")]:
                mappings = workbook[title]
                headings = [c.value for c in mappings[1]]
                expected = {(p["mappingId"], item["id"], item["itemCode"], item["itemName"], p["id"], p["code"], p["name"])
                            for item in records for p in item[field]}
                actual = {tuple(row[:7]) for row in mappings.iter_rows(min_row=2, values_only=True)}
                assert actual == expected, (file, title, actual, expected)
                assert mappings.max_row == len(expected) + 1
                assert headings == ["Mapping ID", "Item ID", "Item Code", "Item Name", label + " ID", label + " Code", label + " Name", "Created At"]
        for worksheet in workbook:
            assert worksheet.freeze_panes == "A2"
            assert worksheet.auto_filter.ref
            assert all(cell.font.bold for cell in worksheet[1])
            assert all(14 <= dimension.width <= 50 for dimension in worksheet.column_dimensions.values())
            assert all(cell.data_type != "f" and cell.hyperlink is None for row in worksheet for cell in row)
        print(f"PASS {file.name}: {len(records)} records; all API fields, types, mappings and formatting verified")


if __name__ == "__main__":
    verify(sys.argv[1])
