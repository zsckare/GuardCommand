// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'app_database.dart';

// ignore_for_file: type=lint
class $CachedShiftsTable extends CachedShifts
    with TableInfo<$CachedShiftsTable, CachedShift> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $CachedShiftsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _shiftIdMeta = const VerificationMeta(
    'shiftId',
  );
  @override
  late final GeneratedColumn<String> shiftId = GeneratedColumn<String>(
    'shift_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _startLocalDateTimeMeta =
      const VerificationMeta('startLocalDateTime');
  @override
  late final GeneratedColumn<DateTime> startLocalDateTime =
      GeneratedColumn<DateTime>(
        'start_local_date_time',
        aliasedName,
        false,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: true,
      );
  static const VerificationMeta _endLocalDateTimeMeta = const VerificationMeta(
    'endLocalDateTime',
  );
  @override
  late final GeneratedColumn<DateTime> endLocalDateTime =
      GeneratedColumn<DateTime>(
        'end_local_date_time',
        aliasedName,
        false,
        type: DriftSqlType.dateTime,
        requiredDuringInsert: true,
      );
  static const VerificationMeta _payloadJsonMeta = const VerificationMeta(
    'payloadJson',
  );
  @override
  late final GeneratedColumn<String> payloadJson = GeneratedColumn<String>(
    'payload_json',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _cachedAtMeta = const VerificationMeta(
    'cachedAt',
  );
  @override
  late final GeneratedColumn<DateTime> cachedAt = GeneratedColumn<DateTime>(
    'cached_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [
    shiftId,
    startLocalDateTime,
    endLocalDateTime,
    payloadJson,
    cachedAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'cached_shifts';
  @override
  VerificationContext validateIntegrity(
    Insertable<CachedShift> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('shift_id')) {
      context.handle(
        _shiftIdMeta,
        shiftId.isAcceptableOrUnknown(data['shift_id']!, _shiftIdMeta),
      );
    } else if (isInserting) {
      context.missing(_shiftIdMeta);
    }
    if (data.containsKey('start_local_date_time')) {
      context.handle(
        _startLocalDateTimeMeta,
        startLocalDateTime.isAcceptableOrUnknown(
          data['start_local_date_time']!,
          _startLocalDateTimeMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_startLocalDateTimeMeta);
    }
    if (data.containsKey('end_local_date_time')) {
      context.handle(
        _endLocalDateTimeMeta,
        endLocalDateTime.isAcceptableOrUnknown(
          data['end_local_date_time']!,
          _endLocalDateTimeMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_endLocalDateTimeMeta);
    }
    if (data.containsKey('payload_json')) {
      context.handle(
        _payloadJsonMeta,
        payloadJson.isAcceptableOrUnknown(
          data['payload_json']!,
          _payloadJsonMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_payloadJsonMeta);
    }
    if (data.containsKey('cached_at')) {
      context.handle(
        _cachedAtMeta,
        cachedAt.isAcceptableOrUnknown(data['cached_at']!, _cachedAtMeta),
      );
    } else if (isInserting) {
      context.missing(_cachedAtMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {shiftId};
  @override
  CachedShift map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return CachedShift(
      shiftId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}shift_id'],
      )!,
      startLocalDateTime: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}start_local_date_time'],
      )!,
      endLocalDateTime: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}end_local_date_time'],
      )!,
      payloadJson: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}payload_json'],
      )!,
      cachedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}cached_at'],
      )!,
    );
  }

  @override
  $CachedShiftsTable createAlias(String alias) {
    return $CachedShiftsTable(attachedDatabase, alias);
  }
}

class CachedShift extends DataClass implements Insertable<CachedShift> {
  final String shiftId;
  final DateTime startLocalDateTime;
  final DateTime endLocalDateTime;
  final String payloadJson;
  final DateTime cachedAt;
  const CachedShift({
    required this.shiftId,
    required this.startLocalDateTime,
    required this.endLocalDateTime,
    required this.payloadJson,
    required this.cachedAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['shift_id'] = Variable<String>(shiftId);
    map['start_local_date_time'] = Variable<DateTime>(startLocalDateTime);
    map['end_local_date_time'] = Variable<DateTime>(endLocalDateTime);
    map['payload_json'] = Variable<String>(payloadJson);
    map['cached_at'] = Variable<DateTime>(cachedAt);
    return map;
  }

  CachedShiftsCompanion toCompanion(bool nullToAbsent) {
    return CachedShiftsCompanion(
      shiftId: Value(shiftId),
      startLocalDateTime: Value(startLocalDateTime),
      endLocalDateTime: Value(endLocalDateTime),
      payloadJson: Value(payloadJson),
      cachedAt: Value(cachedAt),
    );
  }

  factory CachedShift.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return CachedShift(
      shiftId: serializer.fromJson<String>(json['shiftId']),
      startLocalDateTime: serializer.fromJson<DateTime>(
        json['startLocalDateTime'],
      ),
      endLocalDateTime: serializer.fromJson<DateTime>(json['endLocalDateTime']),
      payloadJson: serializer.fromJson<String>(json['payloadJson']),
      cachedAt: serializer.fromJson<DateTime>(json['cachedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'shiftId': serializer.toJson<String>(shiftId),
      'startLocalDateTime': serializer.toJson<DateTime>(startLocalDateTime),
      'endLocalDateTime': serializer.toJson<DateTime>(endLocalDateTime),
      'payloadJson': serializer.toJson<String>(payloadJson),
      'cachedAt': serializer.toJson<DateTime>(cachedAt),
    };
  }

  CachedShift copyWith({
    String? shiftId,
    DateTime? startLocalDateTime,
    DateTime? endLocalDateTime,
    String? payloadJson,
    DateTime? cachedAt,
  }) => CachedShift(
    shiftId: shiftId ?? this.shiftId,
    startLocalDateTime: startLocalDateTime ?? this.startLocalDateTime,
    endLocalDateTime: endLocalDateTime ?? this.endLocalDateTime,
    payloadJson: payloadJson ?? this.payloadJson,
    cachedAt: cachedAt ?? this.cachedAt,
  );
  CachedShift copyWithCompanion(CachedShiftsCompanion data) {
    return CachedShift(
      shiftId: data.shiftId.present ? data.shiftId.value : this.shiftId,
      startLocalDateTime: data.startLocalDateTime.present
          ? data.startLocalDateTime.value
          : this.startLocalDateTime,
      endLocalDateTime: data.endLocalDateTime.present
          ? data.endLocalDateTime.value
          : this.endLocalDateTime,
      payloadJson: data.payloadJson.present
          ? data.payloadJson.value
          : this.payloadJson,
      cachedAt: data.cachedAt.present ? data.cachedAt.value : this.cachedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('CachedShift(')
          ..write('shiftId: $shiftId, ')
          ..write('startLocalDateTime: $startLocalDateTime, ')
          ..write('endLocalDateTime: $endLocalDateTime, ')
          ..write('payloadJson: $payloadJson, ')
          ..write('cachedAt: $cachedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    shiftId,
    startLocalDateTime,
    endLocalDateTime,
    payloadJson,
    cachedAt,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is CachedShift &&
          other.shiftId == this.shiftId &&
          other.startLocalDateTime == this.startLocalDateTime &&
          other.endLocalDateTime == this.endLocalDateTime &&
          other.payloadJson == this.payloadJson &&
          other.cachedAt == this.cachedAt);
}

class CachedShiftsCompanion extends UpdateCompanion<CachedShift> {
  final Value<String> shiftId;
  final Value<DateTime> startLocalDateTime;
  final Value<DateTime> endLocalDateTime;
  final Value<String> payloadJson;
  final Value<DateTime> cachedAt;
  final Value<int> rowid;
  const CachedShiftsCompanion({
    this.shiftId = const Value.absent(),
    this.startLocalDateTime = const Value.absent(),
    this.endLocalDateTime = const Value.absent(),
    this.payloadJson = const Value.absent(),
    this.cachedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  CachedShiftsCompanion.insert({
    required String shiftId,
    required DateTime startLocalDateTime,
    required DateTime endLocalDateTime,
    required String payloadJson,
    required DateTime cachedAt,
    this.rowid = const Value.absent(),
  }) : shiftId = Value(shiftId),
       startLocalDateTime = Value(startLocalDateTime),
       endLocalDateTime = Value(endLocalDateTime),
       payloadJson = Value(payloadJson),
       cachedAt = Value(cachedAt);
  static Insertable<CachedShift> custom({
    Expression<String>? shiftId,
    Expression<DateTime>? startLocalDateTime,
    Expression<DateTime>? endLocalDateTime,
    Expression<String>? payloadJson,
    Expression<DateTime>? cachedAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (shiftId != null) 'shift_id': shiftId,
      if (startLocalDateTime != null)
        'start_local_date_time': startLocalDateTime,
      if (endLocalDateTime != null) 'end_local_date_time': endLocalDateTime,
      if (payloadJson != null) 'payload_json': payloadJson,
      if (cachedAt != null) 'cached_at': cachedAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  CachedShiftsCompanion copyWith({
    Value<String>? shiftId,
    Value<DateTime>? startLocalDateTime,
    Value<DateTime>? endLocalDateTime,
    Value<String>? payloadJson,
    Value<DateTime>? cachedAt,
    Value<int>? rowid,
  }) {
    return CachedShiftsCompanion(
      shiftId: shiftId ?? this.shiftId,
      startLocalDateTime: startLocalDateTime ?? this.startLocalDateTime,
      endLocalDateTime: endLocalDateTime ?? this.endLocalDateTime,
      payloadJson: payloadJson ?? this.payloadJson,
      cachedAt: cachedAt ?? this.cachedAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (shiftId.present) {
      map['shift_id'] = Variable<String>(shiftId.value);
    }
    if (startLocalDateTime.present) {
      map['start_local_date_time'] = Variable<DateTime>(
        startLocalDateTime.value,
      );
    }
    if (endLocalDateTime.present) {
      map['end_local_date_time'] = Variable<DateTime>(endLocalDateTime.value);
    }
    if (payloadJson.present) {
      map['payload_json'] = Variable<String>(payloadJson.value);
    }
    if (cachedAt.present) {
      map['cached_at'] = Variable<DateTime>(cachedAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('CachedShiftsCompanion(')
          ..write('shiftId: $shiftId, ')
          ..write('startLocalDateTime: $startLocalDateTime, ')
          ..write('endLocalDateTime: $endLocalDateTime, ')
          ..write('payloadJson: $payloadJson, ')
          ..write('cachedAt: $cachedAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $CachedShiftResourcesTable extends CachedShiftResources
    with TableInfo<$CachedShiftResourcesTable, CachedShiftResource> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $CachedShiftResourcesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _shiftIdMeta = const VerificationMeta(
    'shiftId',
  );
  @override
  late final GeneratedColumn<String> shiftId = GeneratedColumn<String>(
    'shift_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _resourceTypeMeta = const VerificationMeta(
    'resourceType',
  );
  @override
  late final GeneratedColumn<String> resourceType = GeneratedColumn<String>(
    'resource_type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _payloadJsonMeta = const VerificationMeta(
    'payloadJson',
  );
  @override
  late final GeneratedColumn<String> payloadJson = GeneratedColumn<String>(
    'payload_json',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _cachedAtMeta = const VerificationMeta(
    'cachedAt',
  );
  @override
  late final GeneratedColumn<DateTime> cachedAt = GeneratedColumn<DateTime>(
    'cached_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [
    shiftId,
    resourceType,
    payloadJson,
    cachedAt,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'cached_shift_resources';
  @override
  VerificationContext validateIntegrity(
    Insertable<CachedShiftResource> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('shift_id')) {
      context.handle(
        _shiftIdMeta,
        shiftId.isAcceptableOrUnknown(data['shift_id']!, _shiftIdMeta),
      );
    } else if (isInserting) {
      context.missing(_shiftIdMeta);
    }
    if (data.containsKey('resource_type')) {
      context.handle(
        _resourceTypeMeta,
        resourceType.isAcceptableOrUnknown(
          data['resource_type']!,
          _resourceTypeMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_resourceTypeMeta);
    }
    if (data.containsKey('payload_json')) {
      context.handle(
        _payloadJsonMeta,
        payloadJson.isAcceptableOrUnknown(
          data['payload_json']!,
          _payloadJsonMeta,
        ),
      );
    } else if (isInserting) {
      context.missing(_payloadJsonMeta);
    }
    if (data.containsKey('cached_at')) {
      context.handle(
        _cachedAtMeta,
        cachedAt.isAcceptableOrUnknown(data['cached_at']!, _cachedAtMeta),
      );
    } else if (isInserting) {
      context.missing(_cachedAtMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {shiftId, resourceType};
  @override
  CachedShiftResource map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return CachedShiftResource(
      shiftId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}shift_id'],
      )!,
      resourceType: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}resource_type'],
      )!,
      payloadJson: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}payload_json'],
      )!,
      cachedAt: attachedDatabase.typeMapping.read(
        DriftSqlType.dateTime,
        data['${effectivePrefix}cached_at'],
      )!,
    );
  }

  @override
  $CachedShiftResourcesTable createAlias(String alias) {
    return $CachedShiftResourcesTable(attachedDatabase, alias);
  }
}

class CachedShiftResource extends DataClass
    implements Insertable<CachedShiftResource> {
  final String shiftId;
  final String resourceType;
  final String payloadJson;
  final DateTime cachedAt;
  const CachedShiftResource({
    required this.shiftId,
    required this.resourceType,
    required this.payloadJson,
    required this.cachedAt,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['shift_id'] = Variable<String>(shiftId);
    map['resource_type'] = Variable<String>(resourceType);
    map['payload_json'] = Variable<String>(payloadJson);
    map['cached_at'] = Variable<DateTime>(cachedAt);
    return map;
  }

  CachedShiftResourcesCompanion toCompanion(bool nullToAbsent) {
    return CachedShiftResourcesCompanion(
      shiftId: Value(shiftId),
      resourceType: Value(resourceType),
      payloadJson: Value(payloadJson),
      cachedAt: Value(cachedAt),
    );
  }

  factory CachedShiftResource.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return CachedShiftResource(
      shiftId: serializer.fromJson<String>(json['shiftId']),
      resourceType: serializer.fromJson<String>(json['resourceType']),
      payloadJson: serializer.fromJson<String>(json['payloadJson']),
      cachedAt: serializer.fromJson<DateTime>(json['cachedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'shiftId': serializer.toJson<String>(shiftId),
      'resourceType': serializer.toJson<String>(resourceType),
      'payloadJson': serializer.toJson<String>(payloadJson),
      'cachedAt': serializer.toJson<DateTime>(cachedAt),
    };
  }

  CachedShiftResource copyWith({
    String? shiftId,
    String? resourceType,
    String? payloadJson,
    DateTime? cachedAt,
  }) => CachedShiftResource(
    shiftId: shiftId ?? this.shiftId,
    resourceType: resourceType ?? this.resourceType,
    payloadJson: payloadJson ?? this.payloadJson,
    cachedAt: cachedAt ?? this.cachedAt,
  );
  CachedShiftResource copyWithCompanion(CachedShiftResourcesCompanion data) {
    return CachedShiftResource(
      shiftId: data.shiftId.present ? data.shiftId.value : this.shiftId,
      resourceType: data.resourceType.present
          ? data.resourceType.value
          : this.resourceType,
      payloadJson: data.payloadJson.present
          ? data.payloadJson.value
          : this.payloadJson,
      cachedAt: data.cachedAt.present ? data.cachedAt.value : this.cachedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('CachedShiftResource(')
          ..write('shiftId: $shiftId, ')
          ..write('resourceType: $resourceType, ')
          ..write('payloadJson: $payloadJson, ')
          ..write('cachedAt: $cachedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(shiftId, resourceType, payloadJson, cachedAt);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is CachedShiftResource &&
          other.shiftId == this.shiftId &&
          other.resourceType == this.resourceType &&
          other.payloadJson == this.payloadJson &&
          other.cachedAt == this.cachedAt);
}

class CachedShiftResourcesCompanion
    extends UpdateCompanion<CachedShiftResource> {
  final Value<String> shiftId;
  final Value<String> resourceType;
  final Value<String> payloadJson;
  final Value<DateTime> cachedAt;
  final Value<int> rowid;
  const CachedShiftResourcesCompanion({
    this.shiftId = const Value.absent(),
    this.resourceType = const Value.absent(),
    this.payloadJson = const Value.absent(),
    this.cachedAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  CachedShiftResourcesCompanion.insert({
    required String shiftId,
    required String resourceType,
    required String payloadJson,
    required DateTime cachedAt,
    this.rowid = const Value.absent(),
  }) : shiftId = Value(shiftId),
       resourceType = Value(resourceType),
       payloadJson = Value(payloadJson),
       cachedAt = Value(cachedAt);
  static Insertable<CachedShiftResource> custom({
    Expression<String>? shiftId,
    Expression<String>? resourceType,
    Expression<String>? payloadJson,
    Expression<DateTime>? cachedAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (shiftId != null) 'shift_id': shiftId,
      if (resourceType != null) 'resource_type': resourceType,
      if (payloadJson != null) 'payload_json': payloadJson,
      if (cachedAt != null) 'cached_at': cachedAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  CachedShiftResourcesCompanion copyWith({
    Value<String>? shiftId,
    Value<String>? resourceType,
    Value<String>? payloadJson,
    Value<DateTime>? cachedAt,
    Value<int>? rowid,
  }) {
    return CachedShiftResourcesCompanion(
      shiftId: shiftId ?? this.shiftId,
      resourceType: resourceType ?? this.resourceType,
      payloadJson: payloadJson ?? this.payloadJson,
      cachedAt: cachedAt ?? this.cachedAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (shiftId.present) {
      map['shift_id'] = Variable<String>(shiftId.value);
    }
    if (resourceType.present) {
      map['resource_type'] = Variable<String>(resourceType.value);
    }
    if (payloadJson.present) {
      map['payload_json'] = Variable<String>(payloadJson.value);
    }
    if (cachedAt.present) {
      map['cached_at'] = Variable<DateTime>(cachedAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('CachedShiftResourcesCompanion(')
          ..write('shiftId: $shiftId, ')
          ..write('resourceType: $resourceType, ')
          ..write('payloadJson: $payloadJson, ')
          ..write('cachedAt: $cachedAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

abstract class _$AppDatabase extends GeneratedDatabase {
  _$AppDatabase(QueryExecutor e) : super(e);
  $AppDatabaseManager get managers => $AppDatabaseManager(this);
  late final $CachedShiftsTable cachedShifts = $CachedShiftsTable(this);
  late final $CachedShiftResourcesTable cachedShiftResources =
      $CachedShiftResourcesTable(this);
  @override
  Iterable<TableInfo<Table, Object?>> get allTables =>
      allSchemaEntities.whereType<TableInfo<Table, Object?>>();
  @override
  List<DatabaseSchemaEntity> get allSchemaEntities => [
    cachedShifts,
    cachedShiftResources,
  ];
}

typedef $$CachedShiftsTableCreateCompanionBuilder =
    CachedShiftsCompanion Function({
      required String shiftId,
      required DateTime startLocalDateTime,
      required DateTime endLocalDateTime,
      required String payloadJson,
      required DateTime cachedAt,
      Value<int> rowid,
    });
typedef $$CachedShiftsTableUpdateCompanionBuilder =
    CachedShiftsCompanion Function({
      Value<String> shiftId,
      Value<DateTime> startLocalDateTime,
      Value<DateTime> endLocalDateTime,
      Value<String> payloadJson,
      Value<DateTime> cachedAt,
      Value<int> rowid,
    });

class $$CachedShiftsTableFilterComposer
    extends Composer<_$AppDatabase, $CachedShiftsTable> {
  $$CachedShiftsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get shiftId => $composableBuilder(
    column: $table.shiftId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get startLocalDateTime => $composableBuilder(
    column: $table.startLocalDateTime,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get endLocalDateTime => $composableBuilder(
    column: $table.endLocalDateTime,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get payloadJson => $composableBuilder(
    column: $table.payloadJson,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get cachedAt => $composableBuilder(
    column: $table.cachedAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$CachedShiftsTableOrderingComposer
    extends Composer<_$AppDatabase, $CachedShiftsTable> {
  $$CachedShiftsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get shiftId => $composableBuilder(
    column: $table.shiftId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get startLocalDateTime => $composableBuilder(
    column: $table.startLocalDateTime,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get endLocalDateTime => $composableBuilder(
    column: $table.endLocalDateTime,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get payloadJson => $composableBuilder(
    column: $table.payloadJson,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get cachedAt => $composableBuilder(
    column: $table.cachedAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$CachedShiftsTableAnnotationComposer
    extends Composer<_$AppDatabase, $CachedShiftsTable> {
  $$CachedShiftsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get shiftId =>
      $composableBuilder(column: $table.shiftId, builder: (column) => column);

  GeneratedColumn<DateTime> get startLocalDateTime => $composableBuilder(
    column: $table.startLocalDateTime,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get endLocalDateTime => $composableBuilder(
    column: $table.endLocalDateTime,
    builder: (column) => column,
  );

  GeneratedColumn<String> get payloadJson => $composableBuilder(
    column: $table.payloadJson,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get cachedAt =>
      $composableBuilder(column: $table.cachedAt, builder: (column) => column);
}

class $$CachedShiftsTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $CachedShiftsTable,
          CachedShift,
          $$CachedShiftsTableFilterComposer,
          $$CachedShiftsTableOrderingComposer,
          $$CachedShiftsTableAnnotationComposer,
          $$CachedShiftsTableCreateCompanionBuilder,
          $$CachedShiftsTableUpdateCompanionBuilder,
          (
            CachedShift,
            BaseReferences<_$AppDatabase, $CachedShiftsTable, CachedShift>,
          ),
          CachedShift,
          PrefetchHooks Function()
        > {
  $$CachedShiftsTableTableManager(_$AppDatabase db, $CachedShiftsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$CachedShiftsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$CachedShiftsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$CachedShiftsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> shiftId = const Value.absent(),
                Value<DateTime> startLocalDateTime = const Value.absent(),
                Value<DateTime> endLocalDateTime = const Value.absent(),
                Value<String> payloadJson = const Value.absent(),
                Value<DateTime> cachedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => CachedShiftsCompanion(
                shiftId: shiftId,
                startLocalDateTime: startLocalDateTime,
                endLocalDateTime: endLocalDateTime,
                payloadJson: payloadJson,
                cachedAt: cachedAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String shiftId,
                required DateTime startLocalDateTime,
                required DateTime endLocalDateTime,
                required String payloadJson,
                required DateTime cachedAt,
                Value<int> rowid = const Value.absent(),
              }) => CachedShiftsCompanion.insert(
                shiftId: shiftId,
                startLocalDateTime: startLocalDateTime,
                endLocalDateTime: endLocalDateTime,
                payloadJson: payloadJson,
                cachedAt: cachedAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map((e) => (e.readTable(table), BaseReferences(db, table, e)))
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$CachedShiftsTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $CachedShiftsTable,
      CachedShift,
      $$CachedShiftsTableFilterComposer,
      $$CachedShiftsTableOrderingComposer,
      $$CachedShiftsTableAnnotationComposer,
      $$CachedShiftsTableCreateCompanionBuilder,
      $$CachedShiftsTableUpdateCompanionBuilder,
      (
        CachedShift,
        BaseReferences<_$AppDatabase, $CachedShiftsTable, CachedShift>,
      ),
      CachedShift,
      PrefetchHooks Function()
    >;
typedef $$CachedShiftResourcesTableCreateCompanionBuilder =
    CachedShiftResourcesCompanion Function({
      required String shiftId,
      required String resourceType,
      required String payloadJson,
      required DateTime cachedAt,
      Value<int> rowid,
    });
typedef $$CachedShiftResourcesTableUpdateCompanionBuilder =
    CachedShiftResourcesCompanion Function({
      Value<String> shiftId,
      Value<String> resourceType,
      Value<String> payloadJson,
      Value<DateTime> cachedAt,
      Value<int> rowid,
    });

class $$CachedShiftResourcesTableFilterComposer
    extends Composer<_$AppDatabase, $CachedShiftResourcesTable> {
  $$CachedShiftResourcesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get shiftId => $composableBuilder(
    column: $table.shiftId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get resourceType => $composableBuilder(
    column: $table.resourceType,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get payloadJson => $composableBuilder(
    column: $table.payloadJson,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<DateTime> get cachedAt => $composableBuilder(
    column: $table.cachedAt,
    builder: (column) => ColumnFilters(column),
  );
}

class $$CachedShiftResourcesTableOrderingComposer
    extends Composer<_$AppDatabase, $CachedShiftResourcesTable> {
  $$CachedShiftResourcesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get shiftId => $composableBuilder(
    column: $table.shiftId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get resourceType => $composableBuilder(
    column: $table.resourceType,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get payloadJson => $composableBuilder(
    column: $table.payloadJson,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<DateTime> get cachedAt => $composableBuilder(
    column: $table.cachedAt,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$CachedShiftResourcesTableAnnotationComposer
    extends Composer<_$AppDatabase, $CachedShiftResourcesTable> {
  $$CachedShiftResourcesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get shiftId =>
      $composableBuilder(column: $table.shiftId, builder: (column) => column);

  GeneratedColumn<String> get resourceType => $composableBuilder(
    column: $table.resourceType,
    builder: (column) => column,
  );

  GeneratedColumn<String> get payloadJson => $composableBuilder(
    column: $table.payloadJson,
    builder: (column) => column,
  );

  GeneratedColumn<DateTime> get cachedAt =>
      $composableBuilder(column: $table.cachedAt, builder: (column) => column);
}

class $$CachedShiftResourcesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $CachedShiftResourcesTable,
          CachedShiftResource,
          $$CachedShiftResourcesTableFilterComposer,
          $$CachedShiftResourcesTableOrderingComposer,
          $$CachedShiftResourcesTableAnnotationComposer,
          $$CachedShiftResourcesTableCreateCompanionBuilder,
          $$CachedShiftResourcesTableUpdateCompanionBuilder,
          (
            CachedShiftResource,
            BaseReferences<
              _$AppDatabase,
              $CachedShiftResourcesTable,
              CachedShiftResource
            >,
          ),
          CachedShiftResource,
          PrefetchHooks Function()
        > {
  $$CachedShiftResourcesTableTableManager(
    _$AppDatabase db,
    $CachedShiftResourcesTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$CachedShiftResourcesTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$CachedShiftResourcesTableOrderingComposer(
                $db: db,
                $table: table,
              ),
          createComputedFieldComposer: () =>
              $$CachedShiftResourcesTableAnnotationComposer(
                $db: db,
                $table: table,
              ),
          updateCompanionCallback:
              ({
                Value<String> shiftId = const Value.absent(),
                Value<String> resourceType = const Value.absent(),
                Value<String> payloadJson = const Value.absent(),
                Value<DateTime> cachedAt = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => CachedShiftResourcesCompanion(
                shiftId: shiftId,
                resourceType: resourceType,
                payloadJson: payloadJson,
                cachedAt: cachedAt,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String shiftId,
                required String resourceType,
                required String payloadJson,
                required DateTime cachedAt,
                Value<int> rowid = const Value.absent(),
              }) => CachedShiftResourcesCompanion.insert(
                shiftId: shiftId,
                resourceType: resourceType,
                payloadJson: payloadJson,
                cachedAt: cachedAt,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map((e) => (e.readTable(table), BaseReferences(db, table, e)))
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$CachedShiftResourcesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $CachedShiftResourcesTable,
      CachedShiftResource,
      $$CachedShiftResourcesTableFilterComposer,
      $$CachedShiftResourcesTableOrderingComposer,
      $$CachedShiftResourcesTableAnnotationComposer,
      $$CachedShiftResourcesTableCreateCompanionBuilder,
      $$CachedShiftResourcesTableUpdateCompanionBuilder,
      (
        CachedShiftResource,
        BaseReferences<
          _$AppDatabase,
          $CachedShiftResourcesTable,
          CachedShiftResource
        >,
      ),
      CachedShiftResource,
      PrefetchHooks Function()
    >;

class $AppDatabaseManager {
  final _$AppDatabase _db;
  $AppDatabaseManager(this._db);
  $$CachedShiftsTableTableManager get cachedShifts =>
      $$CachedShiftsTableTableManager(_db, _db.cachedShifts);
  $$CachedShiftResourcesTableTableManager get cachedShiftResources =>
      $$CachedShiftResourcesTableTableManager(_db, _db.cachedShiftResources);
}
