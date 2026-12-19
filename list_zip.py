import zipfile
z = zipfile.ZipFile(r"C:\Users\carlos\AppData\Local\Temp\inter.zip")
for n in z.namelist()[:50]:
    print(n)
print("...")
print("Total archivos:", len(z.namelist()))