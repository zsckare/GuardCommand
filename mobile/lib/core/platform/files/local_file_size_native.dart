import 'dart:io';

Future<int> localFileSize(String path) => File(path).length();
