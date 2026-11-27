import zipfile
z = zipfile.ZipFile(r"C:\Users\carlos\AppData\Local\Temp\gradle-8.5-bin.zip")
for n in z.namelist():
    if "wrapper" in n.lower() and n.endswith(".jar"):
        print(n)
print("---")
# Mostrar algunos entries para ver la estructura
for n in z.namelist()[:20]:
    print(n)